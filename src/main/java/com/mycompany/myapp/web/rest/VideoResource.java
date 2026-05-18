package com.mycompany.myapp.web.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mycompany.myapp.domain.VideoQA;
import com.mycompany.myapp.repository.VideoRepository;
import com.mycompany.myapp.service.VideoService;
import com.mycompany.myapp.service.dto.VideoDTO;
import com.mycompany.myapp.web.rest.errors.BadRequestAlertException;
import com.mycompany.myapp.web.rest.errors.ElasticsearchExceptionMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link com.mycompany.myapp.domain.Video}.
 */
@RestController
@RequestMapping("/api/videos")
public class VideoResource {

    private static final Logger LOG = LoggerFactory.getLogger(VideoResource.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final int UPDATE_QA_FETCH_SIZE = 30;
    private static final int IMAGE_QA_HIGHLIGHT_MAX = 3;
    private static final int ANSWER_SUMMARY_MAX_LENGTH = 900;

    private static final String ENTITY_NAME = "assistantWithVideoVideo";

    @Value("${jhipster.clientApp.name}")
    private String applicationName;

    @Value("${spring.servlet.multipart.location:${java.io.tmpdir}}")
    private String multipartTempLocation;

    private final VideoService videoService;

    private final VideoRepository videoRepository;

    private final com.mycompany.myapp.service.R2StorageService r2StorageService;

    private final com.mycompany.myapp.service.SiliconFlowSTTService sttService;

    private final com.mycompany.myapp.service.VideoToAudioService videoToAudioService;

    private final com.mycompany.myapp.service.VideoAudioExtractService videoAudioExtractService;

    private final com.mycompany.myapp.service.OpenAIService openAIService;

    private final com.mycompany.myapp.service.SubtitleService subtitleService;

    private final com.mycompany.myapp.service.LectureService lectureService;

    private final com.mycompany.myapp.service.FileNodeService fileNodeService;

    private final com.mycompany.myapp.repository.VideoQARepository videoQARepository;

    public VideoResource(
        VideoService videoService,
        VideoRepository videoRepository,
        com.mycompany.myapp.service.R2StorageService r2StorageService,
        com.mycompany.myapp.service.SiliconFlowSTTService sttService,
        com.mycompany.myapp.service.VideoToAudioService videoToAudioService,
        com.mycompany.myapp.service.VideoAudioExtractService videoAudioExtractService,
        com.mycompany.myapp.service.OpenAIService openAIService,
        com.mycompany.myapp.service.SubtitleService subtitleService,
        com.mycompany.myapp.service.LectureService lectureService,
        com.mycompany.myapp.service.FileNodeService fileNodeService,
        com.mycompany.myapp.repository.VideoQARepository videoQARepository
    ) {
        this.videoService = videoService;
        this.videoRepository = videoRepository;
        this.r2StorageService = r2StorageService;
        this.sttService = sttService;
        this.videoToAudioService = videoToAudioService;
        this.videoAudioExtractService = videoAudioExtractService;
        this.openAIService = openAIService;
        this.subtitleService = subtitleService;
        this.lectureService = lectureService;
        this.fileNodeService = fileNodeService;
        this.videoQARepository = videoQARepository;
    }

    /**
     * {@code POST  /videos} : Create a new video.
     */
    @PostMapping("")
    public ResponseEntity<VideoDTO> createVideo(@Valid @RequestBody VideoDTO videoDTO) throws URISyntaxException {
        LOG.debug("REST request to save Video : {}", videoDTO);
        if (videoDTO.getId() != null) {
            throw new BadRequestAlertException("A new video cannot already have an ID", ENTITY_NAME, "idexists");
        }
        videoDTO = videoService.save(videoDTO);
        return ResponseEntity.created(new URI("/api/videos/" + videoDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, videoDTO.getId().toString()))
            .body(videoDTO);
    }

    /**
     * {@code POST  /videos/upload} : Upload a new video file.
     */
    @PostMapping(value = "/upload", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @io.swagger.v3.oas.annotations.Operation(
        summary = "上传视频文件",
        description = "上传视频，本地开发环境直接提取字幕生成讲稿，生产环境上传到 R2"
    )
    public ResponseEntity<VideoDTO> uploadVideo(
        @RequestParam("title") @NotNull String title,
        @RequestParam(value = "description", required = false) String description,
        @RequestParam("file") @NotNull org.springframework.web.multipart.MultipartFile file,
        @RequestParam(value = "folderId", required = false) Long folderId,
        jakarta.servlet.http.HttpServletRequest request
    ) throws URISyntaxException {
        LOG.debug("REST request to upload Video : {}, folderId: {}", title, folderId);
        Path localTempVideoPath = null;

        String currentUser = com.mycompany.myapp.security.SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User not logged in", ENTITY_NAME, "notloggedin"));

        // 判断是否是本地开发环境
        String host = request.getServerName();
        boolean isLocalDev = "localhost".equals(host) || "127.0.0.1".equals(host);
        LOG.info("Upload request from host: {}, isLocalDev: {}", host, isLocalDev);

        try {
            String originalFileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "uploaded-video.mp4";
            String objectName = null;

            VideoDTO videoDTO = new VideoDTO();
            videoDTO.setTitle(title);
            videoDTO.setDescription(description);
            videoDTO.setFileName(originalFileName);
            videoDTO.setFileSize(file.getSize());

            if (isLocalDev) {
                // 本地开发：不上传到 R2，直接处理
                LOG.info("本地开发模式：跳过 R2 上传，直接提取字幕");
                Path tempDir = Path.of(multipartTempLocation);
                Files.createDirectories(tempDir);
                localTempVideoPath = Files.createTempFile(tempDir, "video_upload_", getFileExtension(originalFileName));
                file.transferTo(localTempVideoPath);
                videoDTO.setFilePath("local://" + originalFileName); // 标记为本地文件
                videoDTO.setStatus("PROCESSING"); // 开始处理
            } else {
                // 生产环境：上传到 R2
                objectName = r2StorageService.uploadFile(file);
                videoDTO.setFilePath(objectName);
                videoDTO.setStatus("PROCESSING"); // 开始处理
            }

            videoDTO = videoService.save(videoDTO);

            String fileNodeName = title != null && !title.trim().isEmpty() ? title : originalFileName;
            fileNodeService.createFile(fileNodeName, folderId, videoDTO.getId(), currentUser);
            LOG.info("Created FileNode for video {} in folder {}", videoDTO.getId(), folderId);

            // 异步提取音频和字幕（本地和生产都需要）
            if (isLocalDev) {
                videoAudioExtractService.extractAndUploadAudioFromLocalAsync(
                    videoDTO.getId(),
                    localTempVideoPath.toString(),
                    originalFileName,
                    true
                );
            } else {
                videoAudioExtractService.extractAndUploadAudioFromR2Async(videoDTO.getId(), objectName, originalFileName);
            }

            return ResponseEntity.created(new URI("/api/videos/" + videoDTO.getId()))
                .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, videoDTO.getId().toString()))
                .body(videoDTO);
        } catch (Exception e) {
            cleanupTempFile(localTempVideoPath);
            LOG.error("Error uploading video", e);
            throw new BadRequestAlertException("Failed to upload video: " + e.getMessage(), ENTITY_NAME, "uploadfailed");
        }
    }

    /**
     * {@code POST  /videos/:id/reupload} : 补传视频文件到已有记录，并重新提取字幕。
     */
    @PostMapping(value = "/{id}/reupload", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @io.swagger.v3.oas.annotations.Operation(summary = "补传视频并重新提取字幕", description = "替换现有视频文件，不新增视频记录")
    public ResponseEntity<VideoDTO> reuploadVideo(
        @PathVariable("id") Long id,
        @RequestParam("file") @NotNull MultipartFile file,
        jakarta.servlet.http.HttpServletRequest request
    ) {
        LOG.info("REST request to reupload Video file : {}", id);

        Optional<VideoDTO> existingOpt = videoService.findOne(id);
        if (existingOpt.isEmpty()) {
            throw new BadRequestAlertException("视频不存在", ENTITY_NAME, "idnotfound");
        }

        VideoDTO video = existingOpt.get();
        Path localTempVideoPath = null;
        String uploadedObjectName = null;
        String oldFilePath = video.getFilePath();

        String host = request.getServerName();
        boolean isLocalDev = "localhost".equals(host) || "127.0.0.1".equals(host);

        String originalFileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "reuploaded-video.mp4";

        try {
            video.setFileName(originalFileName);
            video.setFileSize(file.getSize());
            video.setStatus("PROCESSING");

            if (isLocalDev) {
                Path tempDir = Path.of(multipartTempLocation);
                Files.createDirectories(tempDir);
                localTempVideoPath = Files.createTempFile(tempDir, "video_reupload_", getFileExtension(originalFileName));
                file.transferTo(localTempVideoPath);
                video.setFilePath("local://" + originalFileName);
            } else {
                uploadedObjectName = r2StorageService.uploadFile(file);
                video.setFilePath(uploadedObjectName);
            }

            video = videoService.update(video);

            if (!isLocalDev && oldFilePath != null && !oldFilePath.startsWith("local://") && !oldFilePath.equals(uploadedObjectName)) {
                try {
                    r2StorageService.deleteFile(oldFilePath);
                } catch (Exception ex) {
                    LOG.warn("旧视频文件删除失败，videoId: {}, path: {}", id, oldFilePath, ex);
                }
            }

            if (isLocalDev) {
                videoAudioExtractService.extractAndUploadAudioFromLocalAsync(id, localTempVideoPath.toString(), originalFileName, true);
            } else {
                videoAudioExtractService.extractAndUploadAudioFromR2Async(id, uploadedObjectName, originalFileName);
            }

            return ResponseEntity.ok(video);
        } catch (Exception e) {
            cleanupTempFile(localTempVideoPath);
            LOG.error("补传视频失败，videoId: {}", id, e);
            throw new BadRequestAlertException("补传失败: " + e.getMessage(), ENTITY_NAME, "reuploadfailed");
        }
    }

    /**
     * {@code PUT  /videos/:id} : Updates an existing video.
     */
    @PutMapping("/{id}")
    public ResponseEntity<VideoDTO> updateVideo(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody VideoDTO videoDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update Video : {}, {}", id, videoDTO);
        if (videoDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, videoDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }
        if (!videoRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }
        videoDTO = videoService.update(videoDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, videoDTO.getId().toString()))
            .body(videoDTO);
    }

    /**
     * {@code PATCH  /videos/:id} : Partial updates given fields of an existing video.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<VideoDTO> partialUpdateVideo(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody VideoDTO videoDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partial update Video partially : {}, {}", id, videoDTO);
        if (videoDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, videoDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }
        if (!videoRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }
        Optional<VideoDTO> result = videoService.partialUpdate(videoDTO);
        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, videoDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /videos} : get all the videos.
     */
    @GetMapping("")
    public ResponseEntity<List<VideoDTO>> getAllVideos(@org.springdoc.core.annotations.ParameterObject Pageable pageable) {
        LOG.debug("REST request to get a page of Videos");
        Page<VideoDTO> page = videoService.findAll(pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /videos/:id} : get the "id" video.
     */
    @GetMapping("/{id}")
    public ResponseEntity<VideoDTO> getVideo(@PathVariable("id") Long id) {
        LOG.debug("REST request to get Video : {}", id);
        Optional<VideoDTO> videoDTO = videoService.findOne(id);
        return ResponseUtil.wrapOrNotFound(videoDTO);
    }

    /**
     * {@code GET  /videos/:id/url} : Get the download URL for a video.
     */
    @GetMapping("/{id}/url")
    @io.swagger.v3.oas.annotations.Operation(summary = "获取视频下载链接", description = "获取视频的预签名下载 URL（有效期 7 天）")
    public ResponseEntity<java.util.Map<String, String>> getVideoUrl(@PathVariable("id") Long id) {
        LOG.debug("REST request to get Video URL : {}", id);
        try {
            Optional<VideoDTO> videoDTO = videoService.findOne(id);
            if (videoDTO.isEmpty()) {
                throw new BadRequestAlertException("Video not found", ENTITY_NAME, "idnotfound");
            }
            String url = r2StorageService.getFileUrl(videoDTO.get().getFilePath());
            java.util.Map<String, String> response = new java.util.HashMap<>();
            response.put("url", url);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            LOG.error("Error getting video URL", e);
            throw new BadRequestAlertException("Failed to get video URL: " + e.getMessage(), ENTITY_NAME, "urlfailed");
        }
    }

    /**
     * {@code POST  /videos/:id/transcribe} : Extract subtitles from a video.
     */
    @PostMapping("/{id}/transcribe")
    @io.swagger.v3.oas.annotations.Operation(
        summary = "提取视频字幕",
        description = "从已上传的视频中提取字幕（手动触发，一般上传时会自动提取）"
    )
    public ResponseEntity<java.util.Map<String, String>> transcribeVideo(@PathVariable("id") Long id) {
        LOG.debug("REST request to transcribe Video : {}", id);
        Path tempVideoPath = null;
        try {
            Optional<VideoDTO> videoDTO = videoService.findOne(id);
            if (videoDTO.isEmpty()) {
                throw new BadRequestAlertException("Video not found", ENTITY_NAME, "idnotfound");
            }

            String filePath = videoDTO.get().getFilePath();
            if (filePath == null || filePath.startsWith("local://")) {
                throw new BadRequestAlertException("当前视频需要重新上传后再转录", ENTITY_NAME, "needreupload");
            }

            tempVideoPath = r2StorageService.downloadFileToTemp(filePath, getFileExtension(videoDTO.get().getFileName()));
            long originalSize = Files.size(tempVideoPath);

            LOG.info("开始提取音频...");
            byte[] audioData = videoToAudioService.extractAudio(tempVideoPath, videoDTO.get().getFileName());
            LOG.info("音频提取完成，大小: {} MB", String.format("%.2f", audioData.length / 1024.0 / 1024.0));

            String transcription = sttService.transcribeAudio(audioData, "audio.mp3");

            saveOrUpdateSubtitle(id, videoDTO.get(), transcription);

            java.util.Map<String, String> response = new java.util.HashMap<>();
            response.put("text", transcription);
            response.put("originalSize", String.format("%.2f MB", originalSize / 1024.0 / 1024.0));
            response.put("audioSize", String.format("%.2f MB", audioData.length / 1024.0 / 1024.0));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            LOG.error("Error transcribing video", e);
            throw new BadRequestAlertException("Failed to transcribe video: " + e.getMessage(), ENTITY_NAME, "transcribefailed");
        } finally {
            cleanupTempFile(tempVideoPath);
        }
    }

    /**
     * {@code DELETE  /videos/:id} : delete the "id" video.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVideo(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete Video : {}", id);
        try {
            Optional<VideoDTO> videoDTO = videoService.findOne(id);
            if (videoDTO.isPresent() && videoDTO.get().getFilePath() != null && !videoDTO.get().getFilePath().startsWith("local://")) {
                r2StorageService.deleteFile(videoDTO.get().getFilePath());
            }
            videoService.delete(id);
            return ResponseEntity.noContent()
                .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
                .build();
        } catch (Exception e) {
            LOG.error("Error deleting video", e);
            throw new BadRequestAlertException("Failed to delete video: " + e.getMessage(), ENTITY_NAME, "deletefailed");
        }
    }

    /**
     * {@code SEARCH  /videos/_search?query=:query} : search for the video corresponding to the query.
     */
    @GetMapping("/_search")
    public ResponseEntity<List<VideoDTO>> searchVideos(
        @RequestParam("query") String query,
        @org.springdoc.core.annotations.ParameterObject Pageable pageable
    ) {
        LOG.debug("REST request to search for a page of Videos for query {}", query);
        try {
            Page<VideoDTO> page = videoService.search(query, pageable);
            HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
            return ResponseEntity.ok().headers(headers).body(page.getContent());
        } catch (RuntimeException e) {
            throw ElasticsearchExceptionMapper.mapException(e);
        }
    }

    /**
     * {@code POST  /videos/:id/retry-process} : 重试处理失败的视频
     */
    @PostMapping("/{id}/retry-process")
    @io.swagger.v3.oas.annotations.Operation(summary = "重试处理视频", description = "重试处理失败的视频，根据失败状态决定从哪一步重试")
    public ResponseEntity<VideoDTO> retryProcess(@PathVariable("id") Long id) {
        LOG.info("REST request to retry processing Video : {}", id);

        Optional<VideoDTO> videoDTO = videoService.findOne(id);
        if (videoDTO.isEmpty()) {
            throw new BadRequestAlertException("视频不存在", ENTITY_NAME, "idnotfound");
        }

        VideoDTO video = videoDTO.get();
        String status = video.getStatus();

        if ("LECTURE_FAILED".equals(status)) {
            video.setStatus("GENERATING_LECTURE");
            videoService.update(video);
            videoAudioExtractService.retryLectureGenerationAsync(id);
            return ResponseEntity.ok(video);
        }

        if ("SUBTITLE_FAILED".equals(status)) {
            // 当前实现无法直接重试字幕阶段（原始视频流已释放），直接转换为明确可见的终态
            video.setStatus("NEED_REUPLOAD");
            videoService.update(video);
            return ResponseEntity.ok(video);
        }

        if ("NEED_REUPLOAD".equals(status)) {
            throw new BadRequestAlertException("该视频需要重新上传，无法重试", ENTITY_NAME, "needreupload");
        }

        throw new BadRequestAlertException("当前状态不支持重试: " + status, ENTITY_NAME, "invalidstatus");
    }

    /**
     * {@code POST  /videos/:id/regenerate-lecture} : 重新生成单个视频讲稿
     */
    @PostMapping("/{id}/regenerate-lecture")
    @io.swagger.v3.oas.annotations.Operation(summary = "重新生成讲稿", description = "基于已提取字幕，重新异步生成当前视频讲稿")
    public ResponseEntity<VideoDTO> regenerateLecture(@PathVariable("id") Long id) {
        LOG.info("REST request to regenerate lecture for Video : {}", id);

        Optional<VideoDTO> videoDTO = videoService.findOne(id);
        if (videoDTO.isEmpty()) {
            throw new BadRequestAlertException("视频不存在", ENTITY_NAME, "idnotfound");
        }

        VideoDTO video = videoDTO.get();
        if ("GENERATING_LECTURE".equals(video.getStatus())) {
            return ResponseEntity.ok(video);
        }

        String subtitleContent = subtitleService.getSubtitleContentByVideoId(id);
        if (subtitleContent == null || subtitleContent.trim().isEmpty()) {
            throw new BadRequestAlertException("该视频暂无字幕，无法重新生成讲稿", ENTITY_NAME, "subtitlenotfound");
        }

        video.setStatus("GENERATING_LECTURE");
        video = videoService.update(video);
        videoAudioExtractService.retryLectureGenerationAsync(id);
        return ResponseEntity.ok(video);
    }

    /**
     * {@code POST  /videos/regenerate-empty-lectures} : 批量重生成空讲稿
     */
    @PostMapping("/regenerate-empty-lectures")
    @io.swagger.v3.oas.annotations.Operation(
        summary = "批量重生成空讲稿",
        description = "扫描当前用户目录下所有视频，对无讲稿且已有字幕的视频批量触发讲稿重生成，可按状态筛选"
    )
    public ResponseEntity<RegenerateEmptyLecturesResponse> regenerateEmptyLectures(
        @RequestBody(required = false) RegenerateEmptyLecturesRequest request
    ) {
        String currentUser = com.mycompany.myapp.security.SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User not logged in", ENTITY_NAME, "notloggedin"));

        LOG.info("REST request to regenerate empty lectures for user : {}", currentUser);

        Set<String> targetStatuses = parseTargetStatuses(request);
        boolean hasStatusFilter = !targetStatuses.isEmpty();
        int appliedConcurrency = resolveAppliedConcurrency(request);

        List<com.mycompany.myapp.service.dto.FileNodeTreeDTO> tree = fileNodeService.getUserFileTree(currentUser);
        Set<Long> candidateVideoIds = new LinkedHashSet<>();
        collectVideoIds(tree, candidateVideoIds);

        RegenerateEmptyLecturesResponse response = new RegenerateEmptyLecturesResponse();
        response.setTotalVideos(candidateVideoIds.size());
        response.setAppliedConcurrency(appliedConcurrency);
        ExecutorService regenerateExecutor = createRegenerateExecutor(appliedConcurrency);

        try {
            for (Long videoId : candidateVideoIds) {
                Optional<VideoDTO> videoDTO = videoService.findOne(videoId);
                if (videoDTO.isEmpty()) {
                    response.setSkippedMissingVideo(response.getSkippedMissingVideo() + 1);
                    continue;
                }

                VideoDTO video = videoDTO.get();
                String status = video.getStatus() == null ? "" : video.getStatus().trim().toUpperCase(Locale.ROOT);

                if (hasUsableLecture(videoId)) {
                    response.setSkippedHasLecture(response.getSkippedHasLecture() + 1);
                    continue;
                }

                String subtitleContent = subtitleService.getSubtitleContentByVideoId(videoId);
                if (subtitleContent == null || subtitleContent.trim().isEmpty()) {
                    response.setSkippedNoSubtitle(response.getSkippedNoSubtitle() + 1);
                    response.getSkippedNoSubtitleVideos().add(buildNoSubtitleVideoInfo(video));
                    continue;
                }

                if (hasStatusFilter && !targetStatuses.contains(status)) {
                    response.setSkippedStatusUnselected(response.getSkippedStatusUnselected() + 1);
                    continue;
                }

                if (!hasStatusFilter && ("PROCESSING".equals(status) || "GENERATING_LECTURE".equals(status))) {
                    response.setSkippedInProgress(response.getSkippedInProgress() + 1);
                    continue;
                }

                try {
                    video.setStatus("GENERATING_LECTURE");
                    videoService.update(video);
                    submitLectureRegenerationTask(regenerateExecutor, videoId);
                    response.setTriggered(response.getTriggered() + 1);
                    response.getTriggeredVideoIds().add(videoId);
                } catch (Exception ex) {
                    LOG.warn("Failed to trigger lecture regeneration for video {}", videoId, ex);
                    response.setSkippedFailedTrigger(response.getSkippedFailedTrigger() + 1);
                }
            }
        } finally {
            regenerateExecutor.shutdown();
        }

        return ResponseEntity.ok(response);
    }

    /**
     * {@code POST  /videos/:id/ai-explain} : Generate AI explanation for a video.
     */
    @PostMapping("/{id}/ai-explain")
    @io.swagger.v3.oas.annotations.Operation(
        summary = "AI 讲解视频",
        description = "根据视频字幕和提示词，生成 AI 讲解帮助用户理解课程内容"
    )
    public ResponseEntity<AiExplainResponse> generateAiExplanation(
        @PathVariable("id") Long id,
        @Valid @RequestBody AiExplainRequest request
    ) {
        LOG.info("REST request to generate AI explanation for Video : {}", id);

        Optional<VideoDTO> videoDTO = videoService.findOne(id);
        if (videoDTO.isEmpty()) {
            throw new BadRequestAlertException("视频不存在", ENTITY_NAME, "idnotfound");
        }

        VideoDTO video = videoDTO.get();

        String subtitleContent = subtitleService.getSubtitleContentByVideoId(id);
        if (subtitleContent == null || subtitleContent.trim().isEmpty()) {
            throw new BadRequestAlertException("该视频字幕未生成，请等待字幕提取完成", ENTITY_NAME, "subtitlenotfound");
        }

        try {
            String userPrompt = request.getPrompt() != null && !request.getPrompt().trim().isEmpty()
                ? request.getPrompt()
                : "请帮我讲解这个视频的内容";

            // 判断是否是"更新讲稿"请求（包含问答相关关键词）
            boolean isUpdateFromQA = userPrompt.contains("问答") || userPrompt.contains("更新讲稿") || userPrompt.contains("补充");

            String systemPrompt;
            com.mycompany.myapp.domain.enumeration.LectureSourceType sourceType;
            String relatedQaIds = null;

            if (isUpdateFromQA) {
                // 更新讲稿模式：获取现有讲稿和问答历史
                systemPrompt = buildUpdateLecturePrompt(video, subtitleContent, id);
                sourceType = com.mycompany.myapp.domain.enumeration.LectureSourceType.QA_UPDATE;
                // 获取问答ID列表
                relatedQaIds = getRecentQaIds(id);
            } else {
                // 首次生成模式
                systemPrompt = buildNewLecturePrompt(video, subtitleContent);
                sourceType = com.mycompany.myapp.domain.enumeration.LectureSourceType.SUBTITLE;
            }

            List<String> recentQaImageUrls = isUpdateFromQA ? getRecentQaImageUrls(id) : Collections.emptyList();
            String effectiveUserPrompt = userPrompt;
            if (isUpdateFromQA && !recentQaImageUrls.isEmpty()) {
                effectiveUserPrompt =
                    userPrompt +
                    "\n\n【强约束】本次更新必须直接使用随附原图，禁止“复现/重绘/手绘还原/ASCII 图复刻”。" +
                    "请新增“六、图片关联补充”小节，并为每张图插入 Markdown 原图语法 `![问答图片-序号](原图URL)`。" +
                    "每条说明按“图中元素 -> 对应课程知识点 -> 学习建议”输出。";
            }

            LOG.info(
                "调用 AI 生成讲解，模式: {}, 提示词: {}, qa图片数: {}",
                isUpdateFromQA ? "更新" : "首次生成",
                userPrompt,
                recentQaImageUrls.size()
            );
            String aiExplanation = isUpdateFromQA && !recentQaImageUrls.isEmpty()
                ? openAIService.chatWithVision(effectiveUserPrompt, systemPrompt, recentQaImageUrls)
                : openAIService.chat(effectiveUserPrompt, systemPrompt);

            if (isUpdateFromQA && !recentQaImageUrls.isEmpty()) {
                aiExplanation = ensureImageSection(aiExplanation, recentQaImageUrls, buildImageQaHighlights(id));
            }

            com.mycompany.myapp.service.dto.LectureDTO savedLecture = lectureService.createLecture(
                id,
                aiExplanation,
                sourceType,
                relatedQaIds
            );
            LOG.info("讲稿已保存，版本: {}, ID: {}", savedLecture.getVersion(), savedLecture.getId());

            AiExplainResponse response = new AiExplainResponse();
            response.setVideoId(id);
            response.setVideoTitle(video.getTitle());
            response.setPrompt(userPrompt);
            response.setExplanation(aiExplanation);
            response.setLectureId(savedLecture.getId());
            response.setLectureVersion(savedLecture.getVersion());

            LOG.info("AI 讲解生成完成，视频 ID: {}", id);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            LOG.error("AI 讲解生成失败，视频 ID: {}", id, e);
            throw new BadRequestAlertException("AI 讲解生成失败: " + e.getMessage(), ENTITY_NAME, "aiexplainfailed");
        }
    }

    /**
     * 构建首次生成讲稿的提示词
     */
    private String buildNewLecturePrompt(VideoDTO video, String subtitleContent) {
        return (
            "你是一位超级耐心的老师，正在给零基础学生讲这节课。\n\n" +
            "【任务】\n" +
            "把这节课内容整理成学生能直接看懂的讲义。\n\n" +
            "【严格按以下模板输出】\n\n" +
            "## 一、本节课主题\n" +
            "（一句话概括）\n\n" +
            "## 二、为什么学这个？\n" +
            "（2-3句话说明学习价值）\n\n" +
            "## 三、核心概念\n\n" +
            "### 3.1 概念名称\n\n" +
            "**【问题】**\n" +
            "你是不是在想：...\n\n" +
            "**【讲解】**\n" +
            "- 一句话定义\n" +
            "- 生活中的比喻\n" +
            "- 代码示例（如果适用）\n\n" +
            "**【举例】**\n" +
            "```java\n" +
            "// 代码示例\n" +
            "```\n" +
            "运行结果：...\n\n" +
            "**【注意】**\n" +
            "常见误区或注意事项\n\n" +
            "【重点】【难点】（如果是重点或难点请标注）\n\n" +
            "---\n\n" +
            "### 3.2 下一个概念\n" +
            "（继续用 问题-讲解-举例-注意 的结构）\n\n" +
            "## 四、课堂小测\n\n" +
            "**Q1:** [问题]\n\n" +
            "**A:** [答案]\n\n" +
            "---\n\n" +
            "**Q2:** [问题]\n\n" +
            "**A:** [答案]\n\n" +
            "---\n\n" +
            "（注意：每个问题和答案之间必须空一行，每组QA之间用 --- 分隔）\n\n" +
            "## 五、学习建议\n" +
            "（2-3条实用建议）\n\n" +
            "---\n\n" +
            "【视频标题】" +
            video.getTitle() +
            "\n\n" +
            "【视频字幕内容】\n" +
            subtitleContent
        );
    }

    /**
     * 构建更新讲稿的提示词（包含问答历史和现有讲稿）
     */
    private String buildUpdateLecturePrompt(VideoDTO video, String subtitleContent, Long videoId) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是一位超级耐心的老师，正在根据学生的问答反馈来优化讲稿。\n\n");

        // 获取现有讲稿
        var existingLecture = lectureService.getLatestLecture(videoId);
        if (existingLecture.isPresent()) {
            prompt.append("【现有讲稿内容】\n");
            prompt.append(existingLecture.get().getContent());
            prompt.append("\n\n");
        }

        // 获取问答历史
        var qaHistory = getQAHistory(videoId);
        if (!qaHistory.isEmpty()) {
            prompt.append("【学生问答记录】\n");
            prompt.append("以下是学生在学习过程中提出的问题和AI的回答：\n\n");
            prompt.append(qaHistory);
            prompt.append("\n\n");
        }

        prompt.append("【任务】\n");
        prompt.append("请根据学生的问答记录，优化和补充讲稿内容：\n");
        prompt.append("1. 针对学生提问较多的知识点，增加更详细的解释\n");
        prompt.append("2. 补充学生可能遗漏或不理解的内容\n");
        prompt.append("3. 保持原有讲稿的结构和格式\n");
        prompt.append("4. 在相关位置标注【新增】或【补充】\n");
        prompt.append("5. 若问答中包含图片，请结合图片细节更新讲稿，不要忽略图片信息\n\n");

        prompt.append("【输出格式要求】\n");
        prompt.append("保持与原讲稿相同的结构：\n");
        prompt.append("- 本节课主题\n");
        prompt.append("- 为什么学这个\n");
        prompt.append("- 核心概念（问题-讲解-举例-注意）\n");
        prompt.append("- 课堂小测\n");
        prompt.append("- 学习建议\n");
        prompt.append("- 六、图片关联补充（如果问答中有图片则必须输出）\n\n");

        prompt.append("【图片关联补充写作规范】\n");
        prompt.append("1. 必须直接引用原图，不要复现、重绘、ASCII 还原图片。\n");
        prompt.append("2. 每张图都要输出 Markdown 图片语法：![问答图片-序号](原图URL)。\n");
        prompt.append("3. 每条说明都按“图中元素 -> 知识点 -> 学习动作”输出。\n");
        prompt.append("4. 若模型无法读取图片，要明确写“图片读取失败，未纳入本次讲稿更新”。\n\n");

        prompt.append("【视频标题】").append(video.getTitle()).append("\n\n");
        prompt.append("【视频字幕内容】\n").append(subtitleContent);

        return prompt.toString();
    }

    /**
     * 获取视频的问答历史
     */
    private String getQAHistory(Long videoId) {
        StringBuilder history = new StringBuilder();
        var qaList = getRecentQAPage(videoId);
        int index = 1;
        for (var qa : qaList.getContent()) {
            history.append("**问题").append(index).append(":** ").append(qa.getUserQuestion()).append("\n");
            history.append("**回答摘要:** ").append(compactText(qa.getAiAnswer(), ANSWER_SUMMARY_MAX_LENGTH)).append("\n\n");
            List<String> imageUrls = parseImageUrls(qa.getImageUrls());
            if (!imageUrls.isEmpty()) {
                history.append("**问题图片:**\n");
                for (int i = 0; i < imageUrls.size(); i++) {
                    history.append("- 图").append(i + 1).append(": ").append(imageUrls.get(i)).append("\n");
                }
                history.append("\n");
            }
            index++;
        }
        return history.toString();
    }

    /**
     * 获取最近的问答ID列表
     */
    private String getRecentQaIds(Long videoId) {
        var qaList = getRecentQAPage(videoId);
        return qaList.getContent().stream().map(qa -> qa.getId().toString()).reduce((a, b) -> a + "," + b).orElse(null);
    }

    private List<String> getRecentQaImageUrls(Long videoId) {
        return getRecentQAPage(videoId)
            .getContent()
            .stream()
            .flatMap(qa -> parseImageUrls(qa.getImageUrls()).stream())
            .filter(url -> url.startsWith("http://") || url.startsWith("https://"))
            .distinct()
            .limit(8)
            .collect(Collectors.toList());
    }

    private org.springframework.data.domain.Page<VideoQA> getRecentQAPage(Long videoId) {
        return videoQARepository.findByVideoId(videoId, PageRequest.of(0, UPDATE_QA_FETCH_SIZE, Sort.by(Sort.Direction.DESC, "id")));
    }

    private List<String> parseImageUrls(String rawJson) {
        if (rawJson == null || rawJson.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            return OBJECT_MAPPER.readValue(rawJson, OBJECT_MAPPER.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (Exception e) {
            LOG.debug("Failed to parse imageUrls json", e);
            return Collections.emptyList();
        }
    }

    private String compactText(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        String normalized = text.replace("\r", "").replace("\n", " ").replaceAll("\\s{2,}", " ").trim();
        if (normalized.length() <= maxLength) {
            return normalized;
        }
        return normalized.substring(0, Math.max(0, maxLength - 1)) + "…";
    }

    private String buildImageQaHighlights(Long videoId) {
        List<VideoQA> imageQAs = getRecentQAPage(videoId)
            .getContent()
            .stream()
            .filter(qa -> !parseImageUrls(qa.getImageUrls()).isEmpty())
            .limit(IMAGE_QA_HIGHLIGHT_MAX)
            .collect(Collectors.toList());

        if (imageQAs.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < imageQAs.size(); i++) {
            VideoQA qa = imageQAs.get(i);
            sb.append("- 图像问答").append(i + 1).append("：\n");
            sb.append("  - 提问：").append(compactText(qa.getUserQuestion(), 140)).append("\n");
            sb.append("  - 回答摘要：").append(compactText(qa.getAiAnswer(), 220)).append("\n");
        }
        return sb.toString();
    }

    private String ensureImageSection(String lecture, List<String> imageUrls, String highlights) {
        if (lecture == null) {
            lecture = "";
        }
        boolean hasEmbeddedImage = imageUrls.stream().anyMatch(lecture::contains) || lecture.contains("![");
        boolean alreadyHasImageSection = lecture.contains("图片关联补充") && hasEmbeddedImage;
        if (alreadyHasImageSection) {
            return lecture;
        }

        StringBuilder appendix = new StringBuilder(lecture);
        appendix.append("\n\n## 六、图片关联补充（系统兜底）\n");
        appendix.append("本次更新已接入问答图片，共 ").append(imageUrls.size()).append(" 张。以下直接引用原图：\n\n");
        for (int i = 0; i < imageUrls.size(); i++) {
            appendix.append("### 图").append(i + 1).append("\n");
            appendix.append("![问答图片-").append(i + 1).append("](").append(imageUrls.get(i)).append(")\n\n");
        }
        if (highlights != null && !highlights.isBlank()) {
            appendix.append("基于历史图像问答的重点摘要：\n").append(highlights);
        }
        return appendix.toString();
    }

    private boolean hasUsableLecture(Long videoId) {
        return lectureService
            .getLatestLecture(videoId)
            .map(lecture -> lecture.getContent() != null && !lecture.getContent().trim().isEmpty())
            .orElse(false);
    }

    private void collectVideoIds(List<com.mycompany.myapp.service.dto.FileNodeTreeDTO> nodes, Set<Long> videoIds) {
        for (com.mycompany.myapp.service.dto.FileNodeTreeDTO node : nodes) {
            if (node.getVideoId() != null) {
                videoIds.add(node.getVideoId());
            }
            if (node.getChildren() != null && !node.getChildren().isEmpty()) {
                collectVideoIds(node.getChildren(), videoIds);
            }
        }
    }

    private Set<String> parseTargetStatuses(RegenerateEmptyLecturesRequest request) {
        if (request == null || request.getTargetStatuses() == null || request.getTargetStatuses().isEmpty()) {
            return Collections.emptySet();
        }

        return request
            .getTargetStatuses()
            .stream()
            .filter(Objects::nonNull)
            .map(status -> status.trim().toUpperCase(Locale.ROOT))
            .filter(status -> !status.isEmpty())
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private int resolveAppliedConcurrency(RegenerateEmptyLecturesRequest request) {
        int defaultConcurrency = 2;
        int maxAllowedConcurrency = 12;
        if (request == null || request.getMaxConcurrency() == null) {
            return defaultConcurrency;
        }
        return Math.max(1, Math.min(maxAllowedConcurrency, request.getMaxConcurrency()));
    }

    private ExecutorService createRegenerateExecutor(int maxConcurrency) {
        AtomicInteger index = new AtomicInteger(1);
        return Executors.newFixedThreadPool(maxConcurrency, runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("lecture-regenerate-" + index.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        });
    }

    private void submitLectureRegenerationTask(ExecutorService executor, Long videoId) {
        executor.submit(() -> {
            try {
                String subtitleContent = subtitleService.getSubtitleContentByVideoId(videoId);
                if (subtitleContent == null || subtitleContent.trim().isEmpty()) {
                    LOG.warn("Video {} subtitle is empty when task started, skip regeneration", videoId);
                    return;
                }
                videoAudioExtractService.generateAiLecture(videoId, subtitleContent);
            } catch (Exception ex) {
                LOG.warn("Batch regenerate task failed for video {}", videoId, ex);
            }
        });
    }

    private NoSubtitleVideoInfo buildNoSubtitleVideoInfo(VideoDTO video) {
        NoSubtitleVideoInfo info = new NoSubtitleVideoInfo();
        info.setVideoId(video.getId());
        info.setTitle(video.getTitle());
        info.setFileName(video.getFileName());
        info.setStatus(video.getStatus());
        return info;
    }

    private void saveOrUpdateSubtitle(Long videoId, VideoDTO video, String subtitleContent) {
        com.mycompany.myapp.service.dto.SubtitleDTO subtitleDTO = new com.mycompany.myapp.service.dto.SubtitleDTO();
        subtitleDTO.setContent(subtitleContent);
        subtitleDTO.setVideo(video);

        subtitleService.findByVideoId(videoId).ifPresent(existing -> subtitleDTO.setId(existing.getId()));

        if (subtitleDTO.getId() == null) {
            subtitleService.save(subtitleDTO);
            return;
        }
        subtitleService.update(subtitleDTO);
    }

    private void cleanupTempFile(Path tempPath) {
        if (tempPath == null) {
            return;
        }

        try {
            Files.deleteIfExists(tempPath);
        } catch (Exception cleanupEx) {
            LOG.warn("清理临时视频文件失败: {}", tempPath, cleanupEx);
        }
    }

    private String getFileExtension(String fileName) {
        if (fileName != null && fileName.contains(".")) {
            return fileName.substring(fileName.lastIndexOf("."));
        }
        return ".mp4";
    }

    /**
     * AI 讲解请求
     */
    @io.swagger.v3.oas.annotations.media.Schema(description = "AI 讲解请求")
    public static class AiExplainRequest {

        @io.swagger.v3.oas.annotations.media.Schema(description = "AI 讲解提示词", example = "请帮我讲解这个视频中关于并发编程的内容")
        private String prompt;

        public String getPrompt() {
            return prompt;
        }

        public void setPrompt(String prompt) {
            this.prompt = prompt;
        }
    }

    /**
     * AI 讲解响应
     */
    @io.swagger.v3.oas.annotations.media.Schema(description = "AI 讲解响应")
    public static class AiExplainResponse {

        private Long videoId;
        private String videoTitle;
        private String prompt;
        private String explanation;
        private Long lectureId;
        private Integer lectureVersion;

        public Long getVideoId() {
            return videoId;
        }

        public void setVideoId(Long videoId) {
            this.videoId = videoId;
        }

        public String getVideoTitle() {
            return videoTitle;
        }

        public void setVideoTitle(String videoTitle) {
            this.videoTitle = videoTitle;
        }

        public String getPrompt() {
            return prompt;
        }

        public void setPrompt(String prompt) {
            this.prompt = prompt;
        }

        public String getExplanation() {
            return explanation;
        }

        public void setExplanation(String explanation) {
            this.explanation = explanation;
        }

        public Long getLectureId() {
            return lectureId;
        }

        public void setLectureId(Long lectureId) {
            this.lectureId = lectureId;
        }

        public Integer getLectureVersion() {
            return lectureVersion;
        }

        public void setLectureVersion(Integer lectureVersion) {
            this.lectureVersion = lectureVersion;
        }
    }

    /**
     * 批量重生成空讲稿请求
     */
    public static class RegenerateEmptyLecturesRequest {

        private List<String> targetStatuses = new ArrayList<>();
        private Integer maxConcurrency;

        public List<String> getTargetStatuses() {
            return targetStatuses;
        }

        public void setTargetStatuses(List<String> targetStatuses) {
            this.targetStatuses = targetStatuses;
        }

        public Integer getMaxConcurrency() {
            return maxConcurrency;
        }

        public void setMaxConcurrency(Integer maxConcurrency) {
            this.maxConcurrency = maxConcurrency;
        }
    }

    /**
     * 批量重生成空讲稿响应
     */
    public static class RegenerateEmptyLecturesResponse {

        private int totalVideos;
        private int triggered;
        private int appliedConcurrency;
        private int skippedHasLecture;
        private int skippedNoSubtitle;
        private int skippedInProgress;
        private int skippedStatusUnselected;
        private int skippedMissingVideo;
        private int skippedFailedTrigger;
        private List<Long> triggeredVideoIds = new ArrayList<>();
        private List<NoSubtitleVideoInfo> skippedNoSubtitleVideos = new ArrayList<>();

        public int getTotalVideos() {
            return totalVideos;
        }

        public void setTotalVideos(int totalVideos) {
            this.totalVideos = totalVideos;
        }

        public int getTriggered() {
            return triggered;
        }

        public void setTriggered(int triggered) {
            this.triggered = triggered;
        }

        public int getAppliedConcurrency() {
            return appliedConcurrency;
        }

        public void setAppliedConcurrency(int appliedConcurrency) {
            this.appliedConcurrency = appliedConcurrency;
        }

        public int getSkippedHasLecture() {
            return skippedHasLecture;
        }

        public void setSkippedHasLecture(int skippedHasLecture) {
            this.skippedHasLecture = skippedHasLecture;
        }

        public int getSkippedNoSubtitle() {
            return skippedNoSubtitle;
        }

        public void setSkippedNoSubtitle(int skippedNoSubtitle) {
            this.skippedNoSubtitle = skippedNoSubtitle;
        }

        public int getSkippedInProgress() {
            return skippedInProgress;
        }

        public void setSkippedInProgress(int skippedInProgress) {
            this.skippedInProgress = skippedInProgress;
        }

        public int getSkippedStatusUnselected() {
            return skippedStatusUnselected;
        }

        public void setSkippedStatusUnselected(int skippedStatusUnselected) {
            this.skippedStatusUnselected = skippedStatusUnselected;
        }

        public int getSkippedMissingVideo() {
            return skippedMissingVideo;
        }

        public void setSkippedMissingVideo(int skippedMissingVideo) {
            this.skippedMissingVideo = skippedMissingVideo;
        }

        public int getSkippedFailedTrigger() {
            return skippedFailedTrigger;
        }

        public void setSkippedFailedTrigger(int skippedFailedTrigger) {
            this.skippedFailedTrigger = skippedFailedTrigger;
        }

        public List<Long> getTriggeredVideoIds() {
            return triggeredVideoIds;
        }

        public void setTriggeredVideoIds(List<Long> triggeredVideoIds) {
            this.triggeredVideoIds = triggeredVideoIds;
        }

        public List<NoSubtitleVideoInfo> getSkippedNoSubtitleVideos() {
            return skippedNoSubtitleVideos;
        }

        public void setSkippedNoSubtitleVideos(List<NoSubtitleVideoInfo> skippedNoSubtitleVideos) {
            this.skippedNoSubtitleVideos = skippedNoSubtitleVideos;
        }
    }

    public static class NoSubtitleVideoInfo {

        private Long videoId;
        private String title;
        private String fileName;
        private String status;

        public Long getVideoId() {
            return videoId;
        }

        public void setVideoId(Long videoId) {
            this.videoId = videoId;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getFileName() {
            return fileName;
        }

        public void setFileName(String fileName) {
            this.fileName = fileName;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }
}
