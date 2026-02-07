package com.mycompany.myapp.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mycompany.myapp.domain.FileNode;
import com.mycompany.myapp.domain.enumeration.FileNodeType;
import com.mycompany.myapp.repository.FileNodeRepository;
import com.mycompany.myapp.service.dto.DirectoryOptimizeApplyRequest;
import com.mycompany.myapp.service.dto.DirectoryOptimizeApplyResponse;
import com.mycompany.myapp.service.dto.DirectoryOptimizeOperationDTO;
import com.mycompany.myapp.service.dto.DirectoryOptimizePlanDTO;
import com.mycompany.myapp.web.rest.errors.BadRequestAlertException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * AI 目录优化服务
 */
@Service
@Transactional
public class AiDirectoryOptimizeService {

    private static final Logger LOG = LoggerFactory.getLogger(AiDirectoryOptimizeService.class);

    private static final Set<String> VALID_ACTIONS = Set.of("CREATE_FOLDER", "MOVE", "RENAME");
    private static final int MAX_OPERATIONS = 20;

    private final FileNodeRepository fileNodeRepository;
    private final FileNodeService fileNodeService;
    private final OpenAIService openAIService;
    private final ObjectMapper objectMapper;

    public AiDirectoryOptimizeService(
        FileNodeRepository fileNodeRepository,
        FileNodeService fileNodeService,
        OpenAIService openAIService,
        ObjectMapper objectMapper
    ) {
        this.fileNodeRepository = fileNodeRepository;
        this.fileNodeService = fileNodeService;
        this.openAIService = openAIService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public DirectoryOptimizePlanDTO generatePlan(String userId, String goal) {
        List<FileNode> nodes = fileNodeRepository.findByUserLogin(userId);
        if (nodes.isEmpty()) {
            throw new BadRequestAlertException("当前目录为空，无需优化", "fileNode", "emptytree");
        }

        Map<Long, FlatNode> nodeMap = nodes.stream().collect(Collectors.toMap(FileNode::getId, this::toFlatNode));

        String systemPrompt =
            """
            你是一个目录整理助手。请根据当前目录生成可执行的优化方案。
            必须返回 JSON 对象，不要包含 markdown 代码块，不要返回其他文本。
            JSON 格式：
            {
              "summary": "一句话说明优化思路",
              "operations": [
                {
                  "action": "CREATE_FOLDER|MOVE|RENAME",
                  "nodeId": 123,
                  "refId": "newFolderA",
                  "name": "新名称或新文件夹名称",
                  "targetParentId": 456,
                  "targetParentRef": "newFolderA",
                  "reason": "原因"
                }
              ]
            }
            规则：
            1) action=CREATE_FOLDER 时，必须有 name；targetParentId 和 targetParentRef 二选一（都不填表示根目录）；不要填 nodeId。
               若后续操作要引用该新建目录，必须给它设置唯一 refId。
            2) action=MOVE 时，必须有 nodeId；targetParentId 和 targetParentRef 二选一（targetParentId=null 表示根目录）；不要修改文件扩展名。
            3) action=RENAME 时，必须有 nodeId 和 name；不要改成空字符串。
            4) nodeId / targetParentId 必须来自提供的节点列表；targetParentId 必须是文件夹或 null。
               targetParentRef 只能引用前面 CREATE_FOLDER 操作的 refId。
            5) 操作数量必须 <= 20，优先高价值调整，避免无意义移动。
            """;

        String userPrompt =
            "用户优化目标：" +
            (StringUtils.hasText(goal) ? goal : "按学习主题整理目录、合并同类项、命名规范化") +
            "\n当前目录节点(JSON):\n" +
            toJson(nodeMap.values());

        try {
            String aiResponse = openAIService.chat(userPrompt, systemPrompt);
            DirectoryOptimizePlanDTO plan = parsePlan(aiResponse);
            validatePlan(plan, nodeMap);
            return plan;
        } catch (IOException e) {
            throw new BadRequestAlertException("AI 生成目录优化方案失败: " + e.getMessage(), "fileNode", "aiplanfailed");
        }
    }

    public DirectoryOptimizeApplyResponse applyPlan(String userId, DirectoryOptimizeApplyRequest request) {
        if (request == null || request.getOperations() == null || request.getOperations().isEmpty()) {
            throw new BadRequestAlertException("没有可应用的优化操作", "fileNode", "emptyoperations");
        }
        validateOperationCount(request.getOperations().size(), "toomanyoperations");

        DirectoryOptimizeApplyResponse response = new DirectoryOptimizeApplyResponse();
        List<DirectoryOptimizeApplyResponse.ApplyResultItem> results = new ArrayList<>();
        Map<String, Long> createdFolderRefs = new HashMap<>();

        for (DirectoryOptimizeOperationDTO operation : request.getOperations()) {
            DirectoryOptimizeApplyResponse.ApplyResultItem item = new DirectoryOptimizeApplyResponse.ApplyResultItem();
            item.setAction(normalizeAction(operation.getAction()));
            item.setNodeId(operation.getNodeId());

            try {
                applySingleOperation(userId, operation, item, createdFolderRefs);
                item.setSuccess(true);
                response.setSuccessCount(response.getSuccessCount() + 1);
            } catch (Exception e) {
                LOG.warn("应用 AI 目录优化操作失败: action={}, nodeId={}", operation.getAction(), operation.getNodeId(), e);
                item.setSuccess(false);
                item.setMessage(e.getMessage());
                response.setFailedCount(response.getFailedCount() + 1);
            }

            results.add(item);
        }

        response.setResults(results);
        return response;
    }

    private void applySingleOperation(
        String userId,
        DirectoryOptimizeOperationDTO operation,
        DirectoryOptimizeApplyResponse.ApplyResultItem item,
        Map<String, Long> createdFolderRefs
    ) {
        String action = normalizeAction(operation.getAction());
        if (!VALID_ACTIONS.contains(action)) {
            throw new BadRequestAlertException("不支持的操作类型: " + action, "fileNode", "invalidoperation");
        }
        if (!"CREATE_FOLDER".equals(action) && StringUtils.hasText(operation.getRefId())) {
            throw new BadRequestAlertException("只有 CREATE_FOLDER 可以设置 refId", "fileNode", "invalidoperation");
        }

        switch (action) {
            case "CREATE_FOLDER" -> {
                if (!StringUtils.hasText(operation.getName())) {
                    throw new BadRequestAlertException("CREATE_FOLDER 缺少 name", "fileNode", "invalidoperation");
                }
                String refId = normalizeRef(operation.getRefId());
                if (refId != null && createdFolderRefs.containsKey(refId)) {
                    throw new BadRequestAlertException("重复的 refId: " + refId, "fileNode", "invalidoperation");
                }

                Long targetParentId = resolveTargetParentId(operation, createdFolderRefs);
                var created = fileNodeService.createFolder(operation.getName().trim(), targetParentId, userId);
                item.setCreatedNodeId(created.getId());
                if (refId != null) {
                    createdFolderRefs.put(refId, created.getId());
                }
                item.setMessage("已创建文件夹: " + operation.getName());
            }
            case "MOVE" -> {
                if (operation.getNodeId() == null) {
                    throw new BadRequestAlertException("MOVE 缺少 nodeId", "fileNode", "invalidoperation");
                }
                Long targetParentId = resolveTargetParentId(operation, createdFolderRefs);
                fileNodeService.move(operation.getNodeId(), targetParentId, userId);
                item.setMessage("已移动节点: " + operation.getNodeId());
            }
            case "RENAME" -> {
                if (operation.getNodeId() == null || !StringUtils.hasText(operation.getName())) {
                    throw new BadRequestAlertException("RENAME 缺少 nodeId 或 name", "fileNode", "invalidoperation");
                }
                fileNodeService.rename(operation.getNodeId(), operation.getName().trim(), userId);
                item.setMessage("已重命名节点: " + operation.getNodeId());
            }
        }
    }

    private Long resolveTargetParentId(DirectoryOptimizeOperationDTO operation, Map<String, Long> createdFolderRefs) {
        String targetParentRef = normalizeRef(operation.getTargetParentRef());
        if (targetParentRef == null) {
            return operation.getTargetParentId();
        }
        if (operation.getTargetParentId() != null) {
            throw new BadRequestAlertException("targetParentId 和 targetParentRef 不能同时设置", "fileNode", "invalidoperation");
        }
        Long resolvedParentId = createdFolderRefs.get(targetParentRef);
        if (resolvedParentId == null) {
            throw new BadRequestAlertException("未找到 targetParentRef 对应的目录: " + targetParentRef, "fileNode", "invalidoperation");
        }
        return resolvedParentId;
    }

    private FlatNode toFlatNode(FileNode node) {
        FlatNode dto = new FlatNode();
        dto.id = node.getId();
        dto.name = node.getName();
        dto.type = node.getType().name();
        dto.parentId = node.getParent() == null ? null : node.getParent().getId();
        dto.videoId = node.getVideo() == null ? null : node.getVideo().getId();
        return dto;
    }

    private DirectoryOptimizePlanDTO parsePlan(String aiResponse) {
        String json = extractJson(aiResponse);
        try {
            return objectMapper.readValue(json, DirectoryOptimizePlanDTO.class);
        } catch (JsonProcessingException e) {
            throw new BadRequestAlertException("AI 返回格式不是合法 JSON", "fileNode", "invalidairesponse");
        }
    }

    private void validatePlan(DirectoryOptimizePlanDTO plan, Map<Long, FlatNode> nodeMap) {
        if (plan == null) {
            throw new BadRequestAlertException("AI 未返回优化方案", "fileNode", "invalidairesponse");
        }

        if (plan.getOperations() == null) {
            plan.setOperations(new ArrayList<>());
            return;
        }

        validateOperationCount(plan.getOperations().size(), "toomanyaioperations");
        Set<String> knownCreatedRefs = new HashSet<>();

        for (DirectoryOptimizeOperationDTO op : plan.getOperations()) {
            String action = normalizeAction(op.getAction());
            if (!VALID_ACTIONS.contains(action)) {
                throw new BadRequestAlertException("AI 返回了不支持的操作: " + op.getAction(), "fileNode", "invalidaioperation");
            }
            op.setAction(action);
            if (!"CREATE_FOLDER".equals(action) && StringUtils.hasText(op.getRefId())) {
                throw new BadRequestAlertException("只有 CREATE_FOLDER 可以设置 refId", "fileNode", "invalidaioperation");
            }

            if ("CREATE_FOLDER".equals(action)) {
                if (!StringUtils.hasText(op.getName())) {
                    throw new BadRequestAlertException("CREATE_FOLDER 缺少 name", "fileNode", "invalidaioperation");
                }
                validateTargetParentForPlan(op, nodeMap, knownCreatedRefs);
                String refId = normalizeRef(op.getRefId());
                if (refId != null) {
                    if (!knownCreatedRefs.add(refId)) {
                        throw new BadRequestAlertException("AI 返回了重复 refId: " + refId, "fileNode", "invalidaioperation");
                    }
                    op.setRefId(refId);
                }
                continue;
            }

            if (op.getNodeId() == null || !nodeMap.containsKey(op.getNodeId())) {
                throw new BadRequestAlertException("操作引用了不存在的 nodeId: " + op.getNodeId(), "fileNode", "invalidaioperation");
            }

            if ("MOVE".equals(action)) {
                validateTargetParentForPlan(op, nodeMap, knownCreatedRefs);
            }

            if ("RENAME".equals(action) && !StringUtils.hasText(op.getName())) {
                throw new BadRequestAlertException("RENAME 缺少 name", "fileNode", "invalidaioperation");
            }
        }
    }

    private void validateTargetParentForPlan(DirectoryOptimizeOperationDTO op, Map<Long, FlatNode> nodeMap, Set<String> knownCreatedRefs) {
        String targetParentRef = normalizeRef(op.getTargetParentRef());
        if (targetParentRef == null) {
            validateParentNode(op.getTargetParentId(), nodeMap);
            return;
        }
        if (op.getTargetParentId() != null) {
            throw new BadRequestAlertException("targetParentId 和 targetParentRef 不能同时设置", "fileNode", "invalidaioperation");
        }
        if (!knownCreatedRefs.contains(targetParentRef)) {
            throw new BadRequestAlertException("targetParentRef 未定义或顺序错误: " + targetParentRef, "fileNode", "invalidaioperation");
        }
        op.setTargetParentRef(targetParentRef);
    }

    private void validateParentNode(Long parentId, Map<Long, FlatNode> nodeMap) {
        if (parentId == null) {
            return;
        }
        FlatNode parent = nodeMap.get(parentId);
        if (parent == null) {
            throw new BadRequestAlertException("targetParentId 不存在: " + parentId, "fileNode", "invalidaioperation");
        }
        if (!FileNodeType.FOLDER.name().equals(parent.type)) {
            throw new BadRequestAlertException("targetParentId 必须是文件夹: " + parentId, "fileNode", "invalidaioperation");
        }
    }

    private String normalizeAction(String action) {
        return action == null ? "" : action.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeRef(String ref) {
        return StringUtils.hasText(ref) ? ref.trim() : null;
    }

    private void validateOperationCount(int operationCount, String errorKey) {
        if (operationCount > MAX_OPERATIONS) {
            throw new BadRequestAlertException("操作数量不能超过 " + MAX_OPERATIONS + " 条", "fileNode", errorKey);
        }
    }

    private String extractJson(String text) {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new BadRequestAlertException("AI 返回中未找到 JSON 对象", "fileNode", "invalidairesponse");
        }
        return text.substring(start, end + 1);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new BadRequestAlertException("构建 AI 输入失败", "fileNode", "jsonserializefailed");
        }
    }

    private static class FlatNode {

        public Long id;
        public String name;
        public String type;
        public Long parentId;
        public Long videoId;
    }
}
