package com.mycompany.myapp.service;

import com.mycompany.myapp.domain.enumeration.LectureSourceType;
import com.mycompany.myapp.service.dto.SubtitleDTO;
import com.mycompany.myapp.service.dto.VideoDTO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 异步视频处理服务
 * 用户上传视频后，异步完成：提取音频 →（可选）上传音频 → 提取字幕 → 生成 AI 讲解
 */
@Service
public class VideoAudioExtractService {

    private static final Logger LOG = LoggerFactory.getLogger(VideoAudioExtractService.class);

    private final R2StorageService r2StorageService;
    private final VideoToAudioService videoToAudioService;
    private final VideoService videoService;
    private final SiliconFlowSTTService sttService;
    private final SubtitleService subtitleService;
    private final OpenAIService openAIService;
    private final LectureService lectureService;

    public VideoAudioExtractService(
        R2StorageService r2StorageService,
        VideoToAudioService videoToAudioService,
        VideoService videoService,
        SiliconFlowSTTService sttService,
        SubtitleService subtitleService,
        OpenAIService openAIService,
        LectureService lectureService
    ) {
        this.r2StorageService = r2StorageService;
        this.videoToAudioService = videoToAudioService;
        this.videoService = videoService;
        this.sttService = sttService;
        this.subtitleService = subtitleService;
        this.openAIService = openAIService;
        this.lectureService = lectureService;
    }

    @Async
    public void extractAndUploadAudioFromLocalAsync(
        Long videoId,
        String localVideoPath,
        String originalFileName,
        boolean deleteAfterProcess
    ) {
        Path videoPath;
        try {
            videoPath = Path.of(localVideoPath);
        } catch (InvalidPathException ex) {
            LOG.error("本地视频路径无效，视频 ID: {}, 路径: {}", videoId, localVideoPath, ex);
            updateVideoStatus(videoId, "SUBTITLE_FAILED");
            return;
        }

        processVideoFile(videoId, videoPath, originalFileName, deleteAfterProcess, false);
    }

    @Async
    public void extractAndUploadAudioFromR2Async(Long videoId, String objectName, String originalFileName) {
        LOG.info("开始异步处理 R2 视频，视频 ID: {}, 对象名: {}", videoId, objectName);

        Path tempVideoPath = null;
        try {
            tempVideoPath = r2StorageService.downloadFileToTemp(objectName, getFileExtension(originalFileName));
            processVideoFile(videoId, tempVideoPath, originalFileName, true, true);
        } catch (Exception e) {
            LOG.error("从 R2 拉取视频并处理失败，视频 ID: {}, 对象名: {}", videoId, objectName, e);
            updateVideoStatus(videoId, "SUBTITLE_FAILED");
        }
    }

    private void processVideoFile(
        Long videoId,
        Path videoPath,
        String originalFileName,
        boolean deleteSourceAfterProcess,
        boolean uploadAudioToR2
    ) {
        LOG.info("开始异步处理视频文件，视频 ID: {}, 路径: {}", videoId, videoPath);

        String subtitleContent;

        try {
            LOG.info("步骤1: 开始提取音频...");
            byte[] audioData = videoToAudioService.extractAudio(videoPath, originalFileName);
            LOG.info("音频提取完成，大小: {} MB", String.format("%.2f", audioData.length / 1024.0 / 1024.0));

            String audioFileName = getAudioFileName(originalFileName);
            if (uploadAudioToR2) {
                LOG.info("步骤2: 上传音频到 R2...");
                String audioFilePath = r2StorageService.uploadBytes(audioData, audioFileName, "audio/mpeg");
                LOG.info("音频上传成功: {}", audioFilePath);
            } else {
                LOG.info("步骤2: 本地模式，跳过音频上传到 R2");
            }

            LOG.info("步骤3: 开始提取字幕...");
            subtitleContent = sttService.transcribeAudio(audioData, audioFileName);
            LOG.info("字幕提取完成，长度: {} 字符", subtitleContent.length());

            LOG.info("步骤4: 保存字幕到数据库...");
            VideoDTO video = videoService.findOne(videoId).orElseThrow(() -> new RuntimeException("视频不存在: " + videoId));
            saveOrUpdateSubtitle(videoId, video, subtitleContent);

            video.setStatus("SUBTITLED");
            videoService.update(video);
            LOG.info("字幕保存完成，视频 ID: {}", videoId);
        } catch (Exception e) {
            LOG.error("字幕提取失败，视频 ID: {}", videoId, e);
            updateVideoStatus(videoId, "SUBTITLE_FAILED");
            return;
        } finally {
            if (deleteSourceAfterProcess) {
                cleanupTempFile(videoPath);
            }
        }

        generateAiLecture(videoId, subtitleContent);
    }

    /**
     * 生成 AI 讲解
     * 可单独调用用于重试
     */
    public void generateAiLecture(Long videoId, String subtitleContent) {
        LOG.info("步骤5: 开始生成 AI 讲解，视频 ID: {}", videoId);

        try {
            // 更新状态为 GENERATING_LECTURE
            VideoDTO video = videoService.findOne(videoId).orElseThrow(() -> new RuntimeException("视频不存在: " + videoId));
            video.setStatus("GENERATING_LECTURE");
            videoService.update(video);

            // 构建提示词
            String systemPrompt = buildLecturePrompt(video, subtitleContent);
            String userPrompt = "请帮我讲解这个视频的内容";

            // 调用 AI 生成讲解
            LOG.info("调用 AI 生成讲解...");
            String aiExplanation = openAIService.chat(userPrompt, systemPrompt);
            LOG.info("AI 讲解生成完成，长度: {} 字符", aiExplanation.length());

            // 保存讲稿
            LOG.info("步骤6: 保存讲稿到数据库...");
            lectureService.createLecture(videoId, aiExplanation, LectureSourceType.SUBTITLE, null);

            // 更新状态为 COMPLETED
            video = videoService.findOne(videoId).orElseThrow(() -> new RuntimeException("视频不存在: " + videoId));
            video.setStatus("COMPLETED");
            videoService.update(video);

            LOG.info("视频处理完成，视频 ID: {}", videoId);
        } catch (Exception e) {
            LOG.error("AI 讲解生成失败，视频 ID: {}", videoId, e);
            updateVideoStatus(videoId, "LECTURE_FAILED");
        }
    }

    /**
     * 仅重试讲稿生成（字幕已存在）
     */
    @Async
    public void retryLectureGenerationAsync(Long videoId) {
        LOG.info("重试讲稿生成，视频 ID: {}", videoId);

        String subtitleContent = subtitleService.getSubtitleContentByVideoId(videoId);
        if (subtitleContent == null || subtitleContent.isEmpty()) {
            LOG.error("字幕不存在，无法重试生成讲稿，视频 ID: {}", videoId);
            updateVideoStatus(videoId, "NEED_REUPLOAD");
            return;
        }

        generateAiLecture(videoId, subtitleContent);
    }

    private void updateVideoStatus(Long videoId, String status) {
        try {
            VideoDTO video = videoService.findOne(videoId).orElse(null);
            if (video != null) {
                video.setStatus(status);
                videoService.update(video);
            }
        } catch (Exception ex) {
            LOG.error("更新视频状态失败", ex);
        }
    }

    private void saveOrUpdateSubtitle(Long videoId, VideoDTO video, String subtitleContent) {
        SubtitleDTO subtitleDTO = new SubtitleDTO();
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
        try {
            Files.deleteIfExists(tempPath);
        } catch (IOException cleanupEx) {
            LOG.warn("清理临时文件失败: {}", tempPath, cleanupEx);
        }
    }

    private String getAudioFileName(String videoFileName) {
        if (videoFileName != null && videoFileName.contains(".")) {
            return videoFileName.substring(0, videoFileName.lastIndexOf(".")) + ".mp3";
        }
        return "audio.mp3";
    }

    private String getFileExtension(String fileName) {
        if (fileName != null && fileName.contains(".")) {
            return fileName.substring(fileName.lastIndexOf("."));
        }
        return ".mp4";
    }

    /**
     * 构建讲稿生成提示词
     */
    private String buildLecturePrompt(VideoDTO video, String subtitleContent) {
        return (
            "你是一位超级耐心的老师，正在给零基础学生讲这节课。\n\n" +
            "【任务】\n" +
            "把这节课内容整理成学生能直接看懂的讲义。\n\n" +
            "【视频信息】\n" +
            "标题: " +
            video.getTitle() +
            "\n" +
            "描述: " +
            (video.getDescription() != null ? video.getDescription() : "无") +
            "\n\n" +
            "【字幕内容】\n" +
            subtitleContent +
            "\n\n" +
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
            "---\n\n" +
            "## 四、总结\n" +
            "（3-5个要点）\n\n" +
            "## 五、下一步\n" +
            "（建议学习的内容）"
        );
    }
}
