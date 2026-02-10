package com.mycompany.myapp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mycompany.myapp.domain.Video;
import com.mycompany.myapp.domain.VideoQA;
import com.mycompany.myapp.repository.VideoQARepository;
import com.mycompany.myapp.repository.VideoRepository;
import com.mycompany.myapp.repository.search.VideoQASearchRepository;
import com.mycompany.myapp.service.dto.AskQuestionRequest;
import com.mycompany.myapp.service.dto.VideoQADTO;
import com.mycompany.myapp.service.mapper.VideoQAMapper;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * Service Implementation for managing {@link com.mycompany.myapp.domain.VideoQA}.
 */
@Service
@Transactional
public class VideoQAService {

    private static final Logger LOG = LoggerFactory.getLogger(VideoQAService.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final VideoQARepository videoQARepository;

    private final VideoQAMapper videoQAMapper;

    private final VideoQASearchRepository videoQASearchRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private OpenAIService openAIService;

    @Autowired
    private SubtitleService subtitleService;

    @Autowired
    private com.mycompany.myapp.repository.LectureRepository lectureRepository;

    @Autowired
    private R2StorageService r2StorageService;

    public VideoQAService(
        VideoQARepository videoQARepository,
        VideoQAMapper videoQAMapper,
        VideoQASearchRepository videoQASearchRepository
    ) {
        this.videoQARepository = videoQARepository;
        this.videoQAMapper = videoQAMapper;
        this.videoQASearchRepository = videoQASearchRepository;
    }

    /**
     * Save a videoQA.
     *
     * @param videoQADTO the entity to save.
     * @return the persisted entity.
     */
    public VideoQADTO save(VideoQADTO videoQADTO) {
        LOG.debug("Request to save VideoQA : {}", videoQADTO);
        VideoQA videoQA = videoQAMapper.toEntity(videoQADTO);
        videoQA = videoQARepository.save(videoQA);
        videoQASearchRepository.index(videoQA);
        return videoQAMapper.toDto(videoQA);
    }

    /**
     * Update a videoQA.
     *
     * @param videoQADTO the entity to save.
     * @return the persisted entity.
     */
    public VideoQADTO update(VideoQADTO videoQADTO) {
        LOG.debug("Request to update VideoQA : {}", videoQADTO);
        VideoQA videoQA = videoQAMapper.toEntity(videoQADTO);
        videoQA = videoQARepository.save(videoQA);
        videoQASearchRepository.index(videoQA);
        return videoQAMapper.toDto(videoQA);
    }

    /**
     * Partially update a videoQA.
     *
     * @param videoQADTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<VideoQADTO> partialUpdate(VideoQADTO videoQADTO) {
        LOG.debug("Request to partially update VideoQA : {}", videoQADTO);

        return videoQARepository
            .findById(videoQADTO.getId())
            .map(existingVideoQA -> {
                videoQAMapper.partialUpdate(existingVideoQA, videoQADTO);

                return existingVideoQA;
            })
            .map(videoQARepository::save)
            .map(savedVideoQA -> {
                videoQASearchRepository.index(savedVideoQA);
                return savedVideoQA;
            })
            .map(videoQAMapper::toDto);
    }

    /**
     * Get all the videoQAS.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<VideoQADTO> findAll(Pageable pageable) {
        LOG.debug("Request to get all VideoQAS");
        return videoQARepository.findAll(pageable).map(videoQAMapper::toDto);
    }

    /**
     * Get one videoQA by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<VideoQADTO> findOne(Long id) {
        LOG.debug("Request to get VideoQA : {}", id);
        return videoQARepository.findById(id).map(videoQAMapper::toDto);
    }

    /**
     * Delete the videoQA by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete VideoQA : {}", id);
        videoQARepository.deleteById(id);
        videoQASearchRepository.deleteFromIndexById(id);
    }

    /**
     * Search for the videoQA corresponding to the query.
     *
     * @param query the query of the search.
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<VideoQADTO> search(String query, Pageable pageable) {
        LOG.debug("Request to search for a page of VideoQAS for query {}", query);
        return videoQASearchRepository.search(query, pageable).map(videoQAMapper::toDto);
    }

    // ==================== 业务方法 ====================

    /**
     * Get all videoQAS by video id.
     */
    @Transactional(readOnly = true)
    public Page<VideoQADTO> findByVideoId(Long videoId, Pageable pageable) {
        LOG.debug("Request to get VideoQAS by video id: {}", videoId);
        return videoQARepository.findByVideoId(videoId, pageable).map(videoQAMapper::toDto);
    }

    /**
     * 用户针对视频提问，AI 回答并保存到数据库
     */
    public VideoQADTO askQuestion(AskQuestionRequest request) {
        LOG.debug("Request to ask question for video: {}", request);

        Video video = videoRepository
            .findById(request.getVideoId())
            .orElseThrow(() -> new RuntimeException("Video not found with id: " + request.getVideoId()));

        List<String> normalizedImageUrls = normalizeImageUrls(request.getImageUrls());
        String aiAnswer = generateAiAnswer(video, request.getUserQuestion(), normalizedImageUrls);

        VideoQA videoQA = new VideoQA();
        videoQA.setVideo(video);
        videoQA.setUserQuestion(request.getUserQuestion());
        videoQA.setAiAnswer(aiAnswer);
        videoQA.setImageUrls(imageUrlsToJson(normalizedImageUrls));

        videoQA = videoQARepository.save(videoQA);
        videoQASearchRepository.index(videoQA);

        LOG.info("Saved VideoQA with id: {} for video: {}", videoQA.getId(), video.getId());
        return videoQAMapper.toDto(videoQA);
    }

    public String uploadQuestionImage(Long videoId, MultipartFile file, String userLogin) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("图片文件不能为空");
        }
        if (!StringUtils.hasText(file.getContentType()) || !file.getContentType().startsWith("image/")) {
            throw new IllegalArgumentException("仅支持图片类型文件");
        }
        if (file.getSize() > 10 * 1024 * 1024L) {
            throw new IllegalArgumentException("图片大小不能超过 10MB");
        }

        Video video = videoRepository.findById(videoId).orElseThrow(() -> new RuntimeException("Video not found with id: " + videoId));

        String safeUser = sanitizePathSegment(userLogin);
        String safeTopic = sanitizePathSegment(video.getTitle());
        String extension = resolveImageExtension(file);
        String objectName =
            safeUser +
            "/" +
            safeTopic +
            "/" +
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss").format(LocalDateTime.now()) +
            "_" +
            UUID.randomUUID().toString().substring(0, 8) +
            extension;

        String imageBucket = r2StorageService.getImageBucketName();
        String uploadedObject = r2StorageService.uploadFileToBucket(file, imageBucket, objectName);
        String imageUrl = r2StorageService.getFileUrl(imageBucket, uploadedObject);

        LOG.info("问答图片上传成功: videoId={}, bucket={}, object={}", videoId, imageBucket, uploadedObject);
        return imageUrl;
    }

    private String generateAiAnswer(Video video, String userQuestion, List<String> imageUrls) {
        LOG.debug(
            "Generating AI answer for video: {}, question: {}, images: {}",
            video.getId(),
            userQuestion,
            imageUrls == null ? 0 : imageUrls.size()
        );

        String subtitleContent = subtitleService.getSubtitleContentByVideoId(video.getId());
        if (subtitleContent == null || subtitleContent.trim().isEmpty()) {
            return "抱歉，该视频字幕尚未生成，无法基于内容回答问题。请等待字幕提取完成后再试。";
        }

        String systemPrompt = buildSystemPrompt(video, subtitleContent);
        LOG.debug("Built system prompt, length: {} chars", systemPrompt.length());

        try {
            String normalizedQuestion = StringUtils.hasText(userQuestion) ? userQuestion : "请结合这张图片说明重点内容。";
            String aiAnswer;
            if (imageUrls != null && imageUrls.stream().anyMatch(StringUtils::hasText)) {
                aiAnswer = openAIService.chatWithVision(normalizedQuestion, systemPrompt, imageUrls);
            } else {
                aiAnswer = openAIService.chat(normalizedQuestion, systemPrompt);
            }
            LOG.info("AI answer generated successfully for video: {}", video.getId());
            return aiAnswer;
        } catch (Exception e) {
            LOG.error("Failed to generate AI answer for video: {}", video.getId(), e);
            return "抱歉，AI 回答生成失败: " + e.getMessage();
        }
    }

    private String sanitizePathSegment(String value) {
        if (!StringUtils.hasText(value)) {
            return "unknown";
        }
        String sanitized = value
            .trim()
            .replaceAll("[\\\\/:*?\"<>|\\s]+", "_")
            .replaceAll("[^\\p{L}\\p{N}_\\-\\.]", "_")
            .replaceAll("_+", "_");
        sanitized = sanitized.replaceAll("^_+|_+$", "");
        return sanitized.isEmpty() ? "unknown" : sanitized;
    }

    private String resolveImageExtension(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (StringUtils.hasText(name) && name.contains(".")) {
            String ext = name.substring(name.lastIndexOf(".")).toLowerCase();
            if (ext.matches("\\.(jpg|jpeg|png|gif|webp|bmp)")) {
                return ext;
            }
        }
        String contentType = file.getContentType();
        if (contentType == null) {
            return ".jpg";
        }
        return switch (contentType.toLowerCase()) {
            case "image/png" -> ".png";
            case "image/gif" -> ".gif";
            case "image/webp" -> ".webp";
            case "image/bmp" -> ".bmp";
            default -> ".jpg";
        };
    }

    private List<String> normalizeImageUrls(List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            return Collections.emptyList();
        }
        return imageUrls
            .stream()
            .filter(StringUtils::hasText)
            .map(String::trim)
            .filter(url -> url.startsWith("http://") || url.startsWith("https://"))
            .distinct()
            .collect(Collectors.toList());
    }

    private String imageUrlsToJson(List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(imageUrls);
        } catch (Exception e) {
            LOG.warn("Failed to serialize image URLs, count={}", imageUrls.size(), e);
            return null;
        }
    }

    private String buildSystemPrompt(Video video, String subtitleContent) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是一个视频学习助手，帮助用户理解视频内容。\n");
        prompt.append("请基于以下视频的字幕内容，回答用户的问题。\n\n");
        prompt.append("【视频信息】\n");
        prompt.append("标题: ").append(video.getTitle()).append("\n");
        if (video.getDescription() != null && !video.getDescription().isEmpty()) {
            prompt.append("描述: ").append(video.getDescription()).append("\n");
        }
        prompt.append("\n【视频字幕内容】\n");
        prompt.append(subtitleContent);
        prompt.append("\n\n");

        lectureRepository
            .findByVideoIdAndIsLatestTrue(video.getId())
            .ifPresent(lecture -> {
                if (lecture.getContent() != null && !lecture.getContent().isEmpty()) {
                    prompt.append("【AI 讲稿内容】\n");
                    prompt.append(lecture.getContent());
                    prompt.append("\n\n");
                }
            });

        prompt.append("【回答要求】\n");
        prompt.append("1. 请基于字幕内容准确回答问题\n");
        prompt.append("2. 如果字幕中没有相关信息，请如实说明\n");
        prompt.append("3. 回答要清晰、有条理\n");

        return prompt.toString();
    }
}
