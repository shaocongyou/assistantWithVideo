package com.mycompany.myapp.web.rest;

import com.mycompany.myapp.repository.FileNodeRepository;
import com.mycompany.myapp.security.SecurityUtils;
import com.mycompany.myapp.service.AiDirectoryOptimizeService;
import com.mycompany.myapp.service.FileNodeService;
import com.mycompany.myapp.service.dto.BatchCreateFoldersRequest;
import com.mycompany.myapp.service.dto.BatchCreateFoldersResponse;
import com.mycompany.myapp.service.dto.CreateFileRequest;
import com.mycompany.myapp.service.dto.CreateFolderRequest;
import com.mycompany.myapp.service.dto.DirectoryOptimizeApplyRequest;
import com.mycompany.myapp.service.dto.DirectoryOptimizeApplyResponse;
import com.mycompany.myapp.service.dto.DirectoryOptimizePlanDTO;
import com.mycompany.myapp.service.dto.DirectoryOptimizeRequest;
import com.mycompany.myapp.service.dto.FileNodeDTO;
import com.mycompany.myapp.service.dto.FileNodeTreeDTO;
import com.mycompany.myapp.service.dto.MoveRequest;
import com.mycompany.myapp.service.dto.RenameRequest;
import com.mycompany.myapp.web.rest.errors.BadRequestAlertException;
import com.mycompany.myapp.web.rest.errors.ElasticsearchExceptionMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link com.mycompany.myapp.domain.FileNode}.
 */
@RestController
@RequestMapping("/api/file-nodes")
public class FileNodeResource {

    private static final Logger LOG = LoggerFactory.getLogger(FileNodeResource.class);

    private static final String ENTITY_NAME = "assistantWithVideoFileNode";

    @Value("${jhipster.clientApp.name}")
    private String applicationName;

    private final FileNodeService fileNodeService;

    private final FileNodeRepository fileNodeRepository;

    private final AiDirectoryOptimizeService aiDirectoryOptimizeService;

    public FileNodeResource(
        FileNodeService fileNodeService,
        FileNodeRepository fileNodeRepository,
        AiDirectoryOptimizeService aiDirectoryOptimizeService
    ) {
        this.fileNodeService = fileNodeService;
        this.fileNodeRepository = fileNodeRepository;
        this.aiDirectoryOptimizeService = aiDirectoryOptimizeService;
    }

    /**
     * {@code POST  /file-nodes} : Create a new fileNode.
     *
     * @param fileNodeDTO the fileNodeDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new fileNodeDTO, or with status {@code 400 (Bad Request)} if the fileNode has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<FileNodeDTO> createFileNode(@Valid @RequestBody FileNodeDTO fileNodeDTO) throws URISyntaxException {
        LOG.debug("REST request to save FileNode : {}", fileNodeDTO);
        if (fileNodeDTO.getId() != null) {
            throw new BadRequestAlertException("A new fileNode cannot already have an ID", ENTITY_NAME, "idexists");
        }
        fileNodeDTO = fileNodeService.save(fileNodeDTO);
        return ResponseEntity.created(new URI("/api/file-nodes/" + fileNodeDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, fileNodeDTO.getId().toString()))
            .body(fileNodeDTO);
    }

    /**
     * {@code PUT  /file-nodes/:id} : Updates an existing fileNode.
     *
     * @param id the id of the fileNodeDTO to save.
     * @param fileNodeDTO the fileNodeDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated fileNodeDTO,
     * or with status {@code 400 (Bad Request)} if the fileNodeDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the fileNodeDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<FileNodeDTO> updateFileNode(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody FileNodeDTO fileNodeDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update FileNode : {}, {}", id, fileNodeDTO);
        if (fileNodeDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, fileNodeDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!fileNodeRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        fileNodeDTO = fileNodeService.update(fileNodeDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, fileNodeDTO.getId().toString()))
            .body(fileNodeDTO);
    }

    /**
     * {@code PATCH  /file-nodes/:id} : Partial updates given fields of an existing fileNode, field will ignore if it is null
     *
     * @param id the id of the fileNodeDTO to save.
     * @param fileNodeDTO the fileNodeDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated fileNodeDTO,
     * or with status {@code 400 (Bad Request)} if the fileNodeDTO is not valid,
     * or with status {@code 404 (Not Found)} if the fileNodeDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the fileNodeDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<FileNodeDTO> partialUpdateFileNode(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody FileNodeDTO fileNodeDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partial update FileNode partially : {}, {}", id, fileNodeDTO);
        if (fileNodeDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, fileNodeDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!fileNodeRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<FileNodeDTO> result = fileNodeService.partialUpdate(fileNodeDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, fileNodeDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /file-nodes} : get all the fileNodes.
     *
     * @param pageable the pagination information.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of fileNodes in body.
     */
    @GetMapping("")
    public ResponseEntity<List<FileNodeDTO>> getAllFileNodes(@org.springdoc.core.annotations.ParameterObject Pageable pageable) {
        LOG.debug("REST request to get a page of FileNodes");
        Page<FileNodeDTO> page = fileNodeService.findAll(pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /file-nodes/:id} : get the "id" fileNode.
     *
     * @param id the id of the fileNodeDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the fileNodeDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<FileNodeDTO> getFileNode(@PathVariable("id") Long id) {
        LOG.debug("REST request to get FileNode : {}", id);
        Optional<FileNodeDTO> fileNodeDTO = fileNodeService.findOne(id);
        return ResponseUtil.wrapOrNotFound(fileNodeDTO);
    }

    /**
     * {@code DELETE  /file-nodes/:id} : delete the "id" fileNode.
     *
     * @param id the id of the fileNodeDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFileNode(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete FileNode : {}", id);
        fileNodeService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }

    /**
     * {@code SEARCH  /file-nodes/_search?query=:query} : search for the fileNode corresponding
     * to the query.
     *
     * @param query the query of the fileNode search.
     * @param pageable the pagination information.
     * @return the result of the search.
     */
    @GetMapping("/_search")
    public ResponseEntity<List<FileNodeDTO>> searchFileNodes(
        @RequestParam("query") String query,
        @org.springdoc.core.annotations.ParameterObject Pageable pageable
    ) {
        LOG.debug("REST request to search for a page of FileNodes for query {}", query);
        try {
            Page<FileNodeDTO> page = fileNodeService.search(query, pageable);
            HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
            return ResponseEntity.ok().headers(headers).body(page.getContent());
        } catch (RuntimeException e) {
            throw ElasticsearchExceptionMapper.mapException(e);
        }
    }

    // ==================== 文件树业务 API ====================

    /**
     * {@code GET  /file-nodes/tree} : 获取当前用户的完整文件树
     */
    @GetMapping("/tree")
    public ResponseEntity<List<FileNodeTreeDTO>> getUserFileTree() {
        LOG.debug("REST request to get user file tree");
        String currentUser = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User not logged in", ENTITY_NAME, "notloggedin"));
        List<FileNodeTreeDTO> tree = fileNodeService.getUserFileTree(currentUser);
        return ResponseEntity.ok(tree);
    }

    /**
     * {@code GET  /file-nodes/children} : 获取指定文件夹的子节点
     * @param parentId 父节点ID，null 表示根目录
     */
    @GetMapping("/children")
    public ResponseEntity<List<FileNodeDTO>> getChildren(@RequestParam(required = false) Long parentId) {
        LOG.debug("REST request to get children of parent {}", parentId);
        String currentUser = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User not logged in", ENTITY_NAME, "notloggedin"));
        List<FileNodeDTO> children = fileNodeService.getChildren(parentId, currentUser);
        return ResponseEntity.ok(children);
    }

    /**
     * {@code POST  /file-nodes/folder} : 创建文件夹
     */
    @PostMapping("/folder")
    public ResponseEntity<FileNodeDTO> createFolder(@Valid @RequestBody CreateFolderRequest request) throws URISyntaxException {
        LOG.debug("REST request to create folder : {}", request.getName());
        String currentUser = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User not logged in", ENTITY_NAME, "notloggedin"));
        FileNodeDTO result = fileNodeService.createFolder(request.getName(), request.getParentId(), currentUser);
        return ResponseEntity.created(new URI("/api/file-nodes/" + result.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, result.getId().toString()))
            .body(result);
    }

    /**
     * {@code POST  /file-nodes/file} : 创建文件节点（关联视频）
     */
    @PostMapping("/file")
    public ResponseEntity<FileNodeDTO> createFile(@Valid @RequestBody CreateFileRequest request) throws URISyntaxException {
        LOG.debug("REST request to create file : {}", request.getName());
        String currentUser = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User not logged in", ENTITY_NAME, "notloggedin"));
        FileNodeDTO result = fileNodeService.createFile(request.getName(), request.getParentId(), request.getVideoId(), currentUser);
        return ResponseEntity.created(new URI("/api/file-nodes/" + result.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, result.getId().toString()))
            .body(result);
    }

    /**
     * {@code PUT  /file-nodes/:id/rename} : 重命名节点
     */
    @PutMapping("/{id}/rename")
    public ResponseEntity<FileNodeDTO> renameNode(@PathVariable("id") Long id, @Valid @RequestBody RenameRequest request) {
        LOG.debug("REST request to rename FileNode {} to {}", id, request.getNewName());
        String currentUser = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User not logged in", ENTITY_NAME, "notloggedin"));
        FileNodeDTO result = fileNodeService.rename(id, request.getNewName(), currentUser);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .body(result);
    }

    /**
     * {@code PUT  /file-nodes/:id/move} : 移动节点
     */
    @PutMapping("/{id}/move")
    public ResponseEntity<FileNodeDTO> moveNode(@PathVariable("id") Long id, @Valid @RequestBody MoveRequest request) {
        LOG.debug("REST request to move FileNode {} to parent {}", id, request.getNewParentId());
        String currentUser = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User not logged in", ENTITY_NAME, "notloggedin"));
        FileNodeDTO result = fileNodeService.move(id, request.getNewParentId(), currentUser);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .body(result);
    }

    /**
     * {@code DELETE  /file-nodes/:id/recursive} : 递归删除节点（文件夹会删除所有子节点）
     */
    @DeleteMapping("/{id}/recursive")
    public ResponseEntity<Void> deleteNodeRecursive(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete FileNode recursively : {}", id);
        String currentUser = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User not logged in", ENTITY_NAME, "notloggedin"));
        fileNodeService.deleteNode(id, currentUser);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }

    /**
     * {@code POST  /file-nodes/batch-folders} : 批量创建文件夹
     * 用于文件夹上传时一次性创建目录结构
     */
    @PostMapping("/batch-folders")
    public ResponseEntity<BatchCreateFoldersResponse> batchCreateFolders(@Valid @RequestBody BatchCreateFoldersRequest request) {
        LOG.debug("REST request to batch create {} folders", request.getFolders().size());
        String currentUser = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User not logged in", ENTITY_NAME, "notloggedin"));

        // 转换 DTO 到 Service 层的数据结构
        List<FileNodeService.FolderCreateInfo> folderInfos = request
            .getFolders()
            .stream()
            .map(f -> new FileNodeService.FolderCreateInfo(f.getName(), f.getParentId()))
            .collect(java.util.stream.Collectors.toList());

        FileNodeService.BatchCreateFoldersResult result = fileNodeService.batchCreateFolders(folderInfos, currentUser);

        BatchCreateFoldersResponse response = new BatchCreateFoldersResponse(result.getCreated(), result.getExisting());
        return ResponseEntity.ok(response);
    }

    /**
     * {@code POST /file-nodes/ai-optimize/plan} : AI 生成目录优化方案
     */
    @PostMapping("/ai-optimize/plan")
    public ResponseEntity<DirectoryOptimizePlanDTO> generateOptimizePlan(@RequestBody(required = false) DirectoryOptimizeRequest request) {
        String currentUser = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User not logged in", ENTITY_NAME, "notloggedin"));

        String goal = request != null ? request.getGoal() : null;
        DirectoryOptimizePlanDTO plan = aiDirectoryOptimizeService.generatePlan(currentUser, goal);
        return ResponseEntity.ok(plan);
    }

    /**
     * {@code POST /file-nodes/ai-optimize/apply} : 应用目录优化方案
     */
    @PostMapping("/ai-optimize/apply")
    public ResponseEntity<DirectoryOptimizeApplyResponse> applyOptimizePlan(@Valid @RequestBody DirectoryOptimizeApplyRequest request) {
        String currentUser = SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User not logged in", ENTITY_NAME, "notloggedin"));
        DirectoryOptimizeApplyResponse response = aiDirectoryOptimizeService.applyPlan(currentUser, request);
        return ResponseEntity.ok(response);
    }
}
