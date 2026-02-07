package com.mycompany.myapp.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mycompany.myapp.domain.FileNode;
import com.mycompany.myapp.domain.enumeration.FileNodeType;
import com.mycompany.myapp.repository.FileNodeRepository;
import com.mycompany.myapp.service.dto.DirectoryOptimizeApplyRequest;
import com.mycompany.myapp.service.dto.DirectoryOptimizeApplyResponse;
import com.mycompany.myapp.service.dto.DirectoryOptimizeOperationDTO;
import com.mycompany.myapp.service.dto.DirectoryOptimizePlanDTO;
import com.mycompany.myapp.service.dto.FileNodeDTO;
import com.mycompany.myapp.web.rest.errors.BadRequestAlertException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AiDirectoryOptimizeServiceTest {

    @Mock
    private FileNodeRepository fileNodeRepository;

    @Mock
    private FileNodeService fileNodeService;

    @Mock
    private OpenAIService openAIService;

    private AiDirectoryOptimizeService aiDirectoryOptimizeService;

    @BeforeEach
    void setUp() {
        aiDirectoryOptimizeService = new AiDirectoryOptimizeService(fileNodeRepository, fileNodeService, openAIService, new ObjectMapper());
    }

    @Test
    void applyPlan_shouldResolveTargetParentRefAcrossOperations() {
        DirectoryOptimizeApplyRequest request = new DirectoryOptimizeApplyRequest();

        DirectoryOptimizeOperationDTO createFolder = new DirectoryOptimizeOperationDTO();
        createFolder.setAction("CREATE_FOLDER");
        createFolder.setName("Java");
        createFolder.setRefId("java-folder");

        DirectoryOptimizeOperationDTO moveFile = new DirectoryOptimizeOperationDTO();
        moveFile.setAction("MOVE");
        moveFile.setNodeId(2L);
        moveFile.setTargetParentRef("java-folder");

        request.setOperations(List.of(createFolder, moveFile));

        FileNodeDTO createdFolderDto = new FileNodeDTO();
        createdFolderDto.setId(100L);
        when(fileNodeService.createFolder(eq("Java"), eq(null), eq("admin"))).thenReturn(createdFolderDto);

        DirectoryOptimizeApplyResponse response = aiDirectoryOptimizeService.applyPlan("admin", request);

        assertThat(response.getSuccessCount()).isEqualTo(2);
        assertThat(response.getFailedCount()).isEqualTo(0);
        verify(fileNodeService).move(2L, 100L, "admin");
    }

    @Test
    void applyPlan_shouldRejectWhenOperationsExceedLimit() {
        DirectoryOptimizeApplyRequest request = new DirectoryOptimizeApplyRequest();
        List<DirectoryOptimizeOperationDTO> operations = new ArrayList<>();
        for (int i = 0; i < 21; i++) {
            DirectoryOptimizeOperationDTO op = new DirectoryOptimizeOperationDTO();
            op.setAction("RENAME");
            op.setNodeId((long) i + 1);
            op.setName("name-" + i);
            operations.add(op);
        }
        request.setOperations(operations);

        assertThatThrownBy(() -> aiDirectoryOptimizeService.applyPlan("admin", request)).isInstanceOf(BadRequestAlertException.class);
    }

    @Test
    void generatePlan_shouldSupportTargetParentRefFromEarlierCreate() throws IOException {
        when(fileNodeRepository.findByUserLogin("admin")).thenReturn(List.of(folderNode(1L), fileNode(2L, 1L)));
        when(openAIService.chat(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString())).thenReturn(
            """
            {
              "summary": "按主题重组",
              "operations": [
                { "action": "CREATE_FOLDER", "name": "Java", "refId": "java-folder" },
                { "action": "MOVE", "nodeId": 2, "targetParentRef": "java-folder" }
              ]
            }
            """
        );

        DirectoryOptimizePlanDTO plan = aiDirectoryOptimizeService.generatePlan("admin", "按主题整理");

        assertThat(plan.getOperations()).hasSize(2);
        assertThat(plan.getOperations().get(0).getRefId()).isEqualTo("java-folder");
        assertThat(plan.getOperations().get(1).getTargetParentRef()).isEqualTo("java-folder");
    }

    @Test
    void generatePlan_shouldRejectUnknownTargetParentRef() throws IOException {
        when(fileNodeRepository.findByUserLogin("admin")).thenReturn(List.of(folderNode(1L), fileNode(2L, 1L)));
        when(openAIService.chat(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString())).thenReturn(
            """
            {
              "summary": "按主题重组",
              "operations": [
                { "action": "MOVE", "nodeId": 2, "targetParentRef": "unknown-ref" }
              ]
            }
            """
        );

        assertThatThrownBy(() -> aiDirectoryOptimizeService.generatePlan("admin", "按主题整理")).isInstanceOf(
            BadRequestAlertException.class
        );
    }

    private FileNode folderNode(Long id) {
        FileNode node = new FileNode();
        node.setId(id);
        node.setName("folder-" + id);
        node.setType(FileNodeType.FOLDER);
        return node;
    }

    private FileNode fileNode(Long id, Long parentId) {
        FileNode parent = folderNode(parentId);
        FileNode node = new FileNode();
        node.setId(id);
        node.setName("file-" + id + ".mp4");
        node.setType(FileNodeType.FILE);
        node.setParent(parent);
        return node;
    }
}
