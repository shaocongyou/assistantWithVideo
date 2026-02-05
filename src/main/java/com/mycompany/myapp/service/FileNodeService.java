package com.mycompany.myapp.service;

import com.mycompany.myapp.domain.FileNode;
import com.mycompany.myapp.domain.User;
import com.mycompany.myapp.domain.Video;
import com.mycompany.myapp.domain.enumeration.FileNodeType;
import com.mycompany.myapp.repository.FileNodeRepository;
import com.mycompany.myapp.repository.UserRepository;
import com.mycompany.myapp.repository.VideoRepository;
import com.mycompany.myapp.repository.search.FileNodeSearchRepository;
import com.mycompany.myapp.service.dto.FileNodeDTO;
import com.mycompany.myapp.service.dto.FileNodeTreeDTO;
import com.mycompany.myapp.service.mapper.FileNodeMapper;
import com.mycompany.myapp.web.rest.errors.BadRequestAlertException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.mycompany.myapp.domain.FileNode}.
 */
@Service
@Transactional
public class FileNodeService {

    private static final Logger LOG = LoggerFactory.getLogger(FileNodeService.class);

    private final FileNodeRepository fileNodeRepository;

    private final FileNodeMapper fileNodeMapper;

    private final FileNodeSearchRepository fileNodeSearchRepository;

    private final UserRepository userRepository;

    private final VideoRepository videoRepository;

    public FileNodeService(
        FileNodeRepository fileNodeRepository,
        FileNodeMapper fileNodeMapper,
        FileNodeSearchRepository fileNodeSearchRepository,
        UserRepository userRepository,
        VideoRepository videoRepository
    ) {
        this.fileNodeRepository = fileNodeRepository;
        this.fileNodeMapper = fileNodeMapper;
        this.fileNodeSearchRepository = fileNodeSearchRepository;
        this.userRepository = userRepository;
        this.videoRepository = videoRepository;
    }

    /**
     * Save a fileNode.
     *
     * @param fileNodeDTO the entity to save.
     * @return the persisted entity.
     */
    public FileNodeDTO save(FileNodeDTO fileNodeDTO) {
        LOG.debug("Request to save FileNode : {}", fileNodeDTO);
        FileNode fileNode = fileNodeMapper.toEntity(fileNodeDTO);
        fileNode = fileNodeRepository.save(fileNode);
        fileNodeSearchRepository.index(fileNode);
        return fileNodeMapper.toDto(fileNode);
    }

    /**
     * Update a fileNode.
     *
     * @param fileNodeDTO the entity to save.
     * @return the persisted entity.
     */
    public FileNodeDTO update(FileNodeDTO fileNodeDTO) {
        LOG.debug("Request to update FileNode : {}", fileNodeDTO);
        FileNode fileNode = fileNodeMapper.toEntity(fileNodeDTO);
        fileNode = fileNodeRepository.save(fileNode);
        fileNodeSearchRepository.index(fileNode);
        return fileNodeMapper.toDto(fileNode);
    }

    /**
     * Partially update a fileNode.
     *
     * @param fileNodeDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<FileNodeDTO> partialUpdate(FileNodeDTO fileNodeDTO) {
        LOG.debug("Request to partially update FileNode : {}", fileNodeDTO);

        return fileNodeRepository
            .findById(fileNodeDTO.getId())
            .map(existingFileNode -> {
                fileNodeMapper.partialUpdate(existingFileNode, fileNodeDTO);

                return existingFileNode;
            })
            .map(fileNodeRepository::save)
            .map(savedFileNode -> {
                fileNodeSearchRepository.index(savedFileNode);
                return savedFileNode;
            })
            .map(fileNodeMapper::toDto);
    }

    /**
     * Get all the fileNodes.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<FileNodeDTO> findAll(Pageable pageable) {
        LOG.debug("Request to get all FileNodes");
        return fileNodeRepository.findAll(pageable).map(fileNodeMapper::toDto);
    }

    /**
     * Get one fileNode by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<FileNodeDTO> findOne(Long id) {
        LOG.debug("Request to get FileNode : {}", id);
        return fileNodeRepository.findById(id).map(fileNodeMapper::toDto);
    }

    /**
     * Delete the fileNode by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete FileNode : {}", id);
        fileNodeRepository.deleteById(id);
        fileNodeSearchRepository.deleteFromIndexById(id);
    }

    /**
     * Search for the fileNode corresponding to the query.
     *
     * @param query the query of the search.
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<FileNodeDTO> search(String query, Pageable pageable) {
        LOG.debug("Request to search for a page of FileNodes for query {}", query);
        return fileNodeSearchRepository.search(query, pageable).map(fileNodeMapper::toDto);
    }

    // ==================== 业务方法 ====================

    /**
     * 获取指定文件夹的直接子节点
     * @param parentId 父节点ID，null 表示根目录
     * @param userId 用户ID
     * @return 子节点列表
     */
    @Transactional(readOnly = true)
    public List<FileNodeDTO> getChildren(Long parentId, String userId) {
        LOG.debug("Request to get children of parent {} for user {}", parentId, userId);
        // 微服务不验证用户是否存在于本地数据库

        List<FileNode> children;
        if (parentId == null) {
            children = fileNodeRepository.findByParentIsNullAndUserLogin(userId);
        } else {
            // 验证父节点属于当前用户
            FileNode parent = fileNodeRepository
                .findById(parentId)
                .orElseThrow(() -> new BadRequestAlertException("Parent folder not found", "fileNode", "parentnotfound"));
            if (!parent.getUser().getLogin().equals(userId)) {
                throw new BadRequestAlertException("Access denied", "fileNode", "accessdenied");
            }
            children = fileNodeRepository.findByParentIdAndUserLogin(parentId, userId);
        }
        return children.stream().map(fileNodeMapper::toDto).collect(Collectors.toList());
    }

    /**
     * 获取用户的完整文件树
     * @param userId 用户登录名
     * @return 树形结构的文件节点列表
     */
    @Transactional(readOnly = true)
    public List<FileNodeTreeDTO> getUserFileTree(String userId) {
        LOG.debug("Request to get file tree for user {}", userId);
        // 微服务不验证用户是否存在于本地数据库，直接按登录名查询
        List<FileNode> allNodes = fileNodeRepository.findByUserLogin(userId);
        return buildTree(allNodes);
    }

    /**
     * 构建树形结构
     */
    private List<FileNodeTreeDTO> buildTree(List<FileNode> nodes) {
        Map<Long, FileNodeTreeDTO> nodeMap = nodes.stream().collect(Collectors.toMap(FileNode::getId, this::toTreeDTO));

        List<FileNodeTreeDTO> roots = new ArrayList<>();
        for (FileNode node : nodes) {
            FileNodeTreeDTO dto = nodeMap.get(node.getId());
            if (node.getParent() == null) {
                roots.add(dto);
            } else {
                FileNodeTreeDTO parent = nodeMap.get(node.getParent().getId());
                if (parent != null) {
                    parent.getChildren().add(dto);
                }
            }
        }
        return roots;
    }

    private FileNodeTreeDTO toTreeDTO(FileNode node) {
        FileNodeTreeDTO dto = new FileNodeTreeDTO();
        dto.setId(node.getId());
        dto.setName(node.getName());
        dto.setType(node.getType());
        if (node.getVideo() != null) {
            dto.setVideoId(node.getVideo().getId());
        }
        return dto;
    }

    /**
     * 创建文件夹
     */
    public FileNodeDTO createFolder(String name, Long parentId, String userId) {
        LOG.debug("Request to create folder {} under parent {} for user {}", name, parentId, userId);

        if (name == null || name.trim().isEmpty()) {
            throw new BadRequestAlertException("Name cannot be empty", "fileNode", "nameempty");
        }

        // 获取或创建用户（微服务场景下用户可能不存在于本地数据库）
        User user = userRepository
            .findOneByLogin(userId)
            .orElseGet(() -> {
                User newUser = new User();
                newUser.setId(userId); // User 的 id 是 String 类型
                newUser.setLogin(userId);
                newUser.setActivated(true);
                return userRepository.save(newUser);
            });

        FileNode folder = new FileNode();
        folder.setName(name.trim());
        folder.setType(FileNodeType.FOLDER);
        folder.setUser(user);

        if (parentId != null) {
            FileNode parent = fileNodeRepository
                .findById(parentId)
                .orElseThrow(() -> new BadRequestAlertException("Parent folder not found", "fileNode", "parentnotfound"));
            if (!parent.getUser().getLogin().equals(userId)) {
                throw new BadRequestAlertException("Access denied", "fileNode", "accessdenied");
            }
            if (parent.getType() != FileNodeType.FOLDER) {
                throw new BadRequestAlertException("Parent must be a folder", "fileNode", "parentnotfolder");
            }
            folder.setParent(parent);
        }

        folder = fileNodeRepository.save(folder);
        fileNodeSearchRepository.index(folder);
        return fileNodeMapper.toDto(folder);
    }

    /**
     * 创建文件节点（关联视频）
     */
    public FileNodeDTO createFile(String name, Long parentId, Long videoId, String userId) {
        LOG.debug("Request to create file {} under parent {} with video {} for user {}", name, parentId, videoId, userId);

        if (name == null || name.trim().isEmpty()) {
            throw new BadRequestAlertException("Name cannot be empty", "fileNode", "nameempty");
        }
        if (videoId == null) {
            throw new BadRequestAlertException("Video reference is required", "fileNode", "videorequired");
        }

        // 获取或创建用户
        User user = userRepository
            .findOneByLogin(userId)
            .orElseGet(() -> {
                User newUser = new User();
                newUser.setId(userId); // User 的 id 是 String 类型
                newUser.setLogin(userId);
                newUser.setActivated(true);
                return userRepository.save(newUser);
            });

        Video video = videoRepository
            .findById(videoId)
            .orElseThrow(() -> new BadRequestAlertException("Video not found", "fileNode", "videonotfound"));

        FileNode file = new FileNode();
        file.setName(name.trim());
        file.setType(FileNodeType.FILE);
        file.setUser(user);
        file.setVideo(video);

        if (parentId != null) {
            FileNode parent = fileNodeRepository
                .findById(parentId)
                .orElseThrow(() -> new BadRequestAlertException("Parent folder not found", "fileNode", "parentnotfound"));
            if (!parent.getUser().getLogin().equals(userId)) {
                throw new BadRequestAlertException("Access denied", "fileNode", "accessdenied");
            }
            if (parent.getType() != FileNodeType.FOLDER) {
                throw new BadRequestAlertException("Parent must be a folder", "fileNode", "parentnotfolder");
            }
            file.setParent(parent);
        }

        file = fileNodeRepository.save(file);
        fileNodeSearchRepository.index(file);
        return fileNodeMapper.toDto(file);
    }

    /**
     * 重命名节点
     */
    public FileNodeDTO rename(Long nodeId, String newName, String userId) {
        LOG.debug("Request to rename node {} to {} for user {}", nodeId, newName, userId);

        if (newName == null || newName.trim().isEmpty()) {
            throw new BadRequestAlertException("Name cannot be empty", "fileNode", "nameempty");
        }

        FileNode node = fileNodeRepository
            .findById(nodeId)
            .orElseThrow(() -> new BadRequestAlertException("FileNode not found", "fileNode", "nodenotfound"));

        // 微服务场景：直接验证节点所属用户的登录名
        if (!node.getUser().getLogin().equals(userId)) {
            throw new BadRequestAlertException("Access denied", "fileNode", "accessdenied");
        }

        node.setName(newName.trim());
        node = fileNodeRepository.save(node);
        fileNodeSearchRepository.index(node);
        return fileNodeMapper.toDto(node);
    }

    /**
     * 移动节点到新位置
     */
    public FileNodeDTO move(Long nodeId, Long newParentId, String userId) {
        LOG.debug("Request to move node {} to parent {} for user {}", nodeId, newParentId, userId);

        FileNode node = fileNodeRepository
            .findById(nodeId)
            .orElseThrow(() -> new BadRequestAlertException("FileNode not found", "fileNode", "nodenotfound"));

        // 微服务场景：直接验证节点所属用户的登录名
        if (!node.getUser().getLogin().equals(userId)) {
            throw new BadRequestAlertException("Access denied", "fileNode", "accessdenied");
        }

        if (newParentId != null) {
            FileNode newParent = fileNodeRepository
                .findById(newParentId)
                .orElseThrow(() -> new BadRequestAlertException("Target folder not found", "fileNode", "targetnotfound"));

            if (!newParent.getUser().getLogin().equals(userId)) {
                throw new BadRequestAlertException("Access denied", "fileNode", "accessdenied");
            }

            if (newParent.getType() != FileNodeType.FOLDER) {
                throw new BadRequestAlertException("Target must be a folder", "fileNode", "targetnotfolder");
            }

            // 检查循环引用：不能把文件夹移动到自己的子文件夹里
            if (node.getType() == FileNodeType.FOLDER && isDescendant(newParentId, nodeId)) {
                throw new BadRequestAlertException("Cannot move folder into its own descendant", "fileNode", "circularreference");
            }

            node.setParent(newParent);
        } else {
            node.setParent(null);
        }

        node = fileNodeRepository.save(node);
        fileNodeSearchRepository.index(node);
        return fileNodeMapper.toDto(node);
    }

    /**
     * 检查 targetId 是否是 ancestorId 的后代
     */
    private boolean isDescendant(Long targetId, Long ancestorId) {
        FileNode current = fileNodeRepository.findById(targetId).orElse(null);
        while (current != null) {
            if (current.getId().equals(ancestorId)) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }

    /**
     * 删除节点（文件夹会递归删除子节点）
     */
    public void deleteNode(Long nodeId, String userId) {
        LOG.debug("Request to delete node {} for user {}", nodeId, userId);

        FileNode node = fileNodeRepository
            .findById(nodeId)
            .orElseThrow(() -> new BadRequestAlertException("FileNode not found", "fileNode", "nodenotfound"));

        // 微服务场景：直接验证节点所属用户的登录名
        if (!node.getUser().getLogin().equals(userId)) {
            throw new BadRequestAlertException("Access denied", "fileNode", "accessdenied");
        }

        // 递归删除子节点
        deleteNodeRecursively(node);
    }

    private void deleteNodeRecursively(FileNode node) {
        // 先删除所有子节点
        List<FileNode> children = fileNodeRepository.findDirectChildren(node.getId());
        for (FileNode child : children) {
            deleteNodeRecursively(child);
        }
        // 删除当前节点
        fileNodeRepository.delete(node);
        fileNodeSearchRepository.deleteFromIndexById(node.getId());
    }

    /**
     * 批量创建文件夹
     * @param folders 文件夹列表，每个包含 name 和 parentId
     * @param userId 用户登录名
     * @return 创建结果，包含已创建和已存在的文件夹
     */
    public BatchCreateFoldersResult batchCreateFolders(List<FolderCreateInfo> folders, String userId) {
        LOG.debug("Request to batch create {} folders for user {}", folders.size(), userId);

        List<FileNodeDTO> created = new ArrayList<>();
        List<FileNodeDTO> existing = new ArrayList<>();

        for (FolderCreateInfo info : folders) {
            // 检查是否已存在同名文件夹
            Optional<FileNode> existingFolder = findFolderByNameAndParent(info.getName(), info.getParentId(), userId);

            if (existingFolder.isPresent()) {
                existing.add(fileNodeMapper.toDto(existingFolder.get()));
            } else {
                FileNodeDTO newFolder = createFolder(info.getName(), info.getParentId(), userId);
                created.add(newFolder);
            }
        }

        return new BatchCreateFoldersResult(created, existing);
    }

    /**
     * 根据名称和父节点查找文件夹
     */
    private Optional<FileNode> findFolderByNameAndParent(String name, Long parentId, String userId) {
        List<FileNode> candidates;
        if (parentId == null) {
            candidates = fileNodeRepository.findByParentIsNullAndUserLogin(userId);
        } else {
            candidates = fileNodeRepository.findByParentIdAndUserLogin(parentId, userId);
        }

        return candidates.stream().filter(n -> n.getType() == FileNodeType.FOLDER && n.getName().equalsIgnoreCase(name)).findFirst();
    }

    /**
     * 文件夹创建信息
     */
    public static class FolderCreateInfo {

        private String name;
        private Long parentId;

        public FolderCreateInfo() {}

        public FolderCreateInfo(String name, Long parentId) {
            this.name = name;
            this.parentId = parentId;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Long getParentId() {
            return parentId;
        }

        public void setParentId(Long parentId) {
            this.parentId = parentId;
        }
    }

    /**
     * 批量创建文件夹结果
     */
    public static class BatchCreateFoldersResult {

        private List<FileNodeDTO> created;
        private List<FileNodeDTO> existing;

        public BatchCreateFoldersResult(List<FileNodeDTO> created, List<FileNodeDTO> existing) {
            this.created = created;
            this.existing = existing;
        }

        public List<FileNodeDTO> getCreated() {
            return created;
        }

        public List<FileNodeDTO> getExisting() {
            return existing;
        }
    }
}
