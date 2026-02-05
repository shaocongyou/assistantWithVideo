package com.mycompany.myapp.service;

import com.mycompany.myapp.domain.enumeration.LectureSourceType;
import com.mycompany.myapp.service.dto.SubtitleDTO;
import com.mycompany.myapp.service.dto.VideoDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 异步视频处理服务
 * 用户上传视频后，异步完成：提取音频 → 上传音频 → 提取字幕 → 生成 AI 讲解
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
    public void extractAndUploadAudioAsync(Long videoId, byte[] videoData, String originalFileName) {
        LOG.info("开始异步处理视频，视频 ID: {}, 文件名: {}", videoId, originalFileName);

        String subtitleContent = null;

        try {
            LOG.info("步骤1: 开始提取音频...");
            byte[] audioData = videoToAudioService.extractAudio(videoData, originalFileName);
            LOG.info("音频提取完成，大小: {} MB", String.format("%.2f", audioData.length / 1024.0 / 1024.0));

            LOG.info("步骤2: 上传音频到 R2...");
            String audioFileName = getAudioFileName(originalFileName);
            String audioFilePath = r2StorageService.uploadBytes(audioData, audioFileName, "audio/mpeg");
            LOG.info("音频上传成功: {}", audioFilePath);

            LOG.info("步骤3: 开始提取字幕...");
            subtitleContent = sttService.transcribeAudio(audioData, audioFileName);
            LOG.info("字幕提取完成，长度: {} 字符", subtitleContent.length());

            LOG.info("步骤4: 保存字幕到数据库...");
            VideoDTO video = videoService.findOne(videoId).orElseThrow(() -> new RuntimeException("视频不存在: " + videoId));
            SubtitleDTO subtitleDTO = new SubtitleDTO();
            subtitleDTO.setContent(subtitleContent);
            subtitleDTO.setVideo(video);
            subtitleService.save(subtitleDTO);

            // 更新状态为 SUBTITLED
            video.setStatus("SUBTITLED");
            videoService.update(video);
            LOG.info("字幕保存完成，视频 ID: {}", videoId);
        } catch (Exception e) {
            LOG.error("字幕提取失败，视频 ID: {}", videoId, e);
            updateVideoStatus(videoId, "SUBTITLE_FAILED");
            return;
        }

        // 步骤5: 自动生成 AI 讲解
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
     * 重试处理失败的视频
     */
    @Async
    public void retryProcessAsync(Long videoId) {
        LOG.info("重试处理视频，视频 ID: {}", videoId);

        VideoDTO video = videoService.findOne(videoId).orElse(null);
        if (video == null) {
            LOG.error("视频不存在: {}", videoId);
            return;
        }

        String status = video.getStatus();

        if ("LECTURE_FAILED".equals(status)) {
            // 讲解生成失败，使用已有字幕重新生成
            String subtitleContent = subtitleService.getSubtitleContentByVideoId(videoId);
            if (subtitleContent == null || subtitleContent.isEmpty()) {
                LOG.error("字幕不存在，无法重试生成讲解，视频 ID: {}", videoId);
                return;
            }
            generateAiLecture(videoId, subtitleContent);
        } else if ("SUBTITLE_FAILED".equals(status)) {
            // 字幕提取失败，需要重新获取视频数据
            // 由于视频数据不在数据库中，需要从存储获取
            LOG.warn("字幕提取失败的重试需要重新上传视频，视频 ID: {}", videoId);
            updateVideoStatus(videoId, "NEED_REUPLOAD");
        } else {
            LOG.warn("视频状态不支持重试: {}, 视频 ID: {}", status, videoId);
        }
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

    private String getAudioFileName(String videoFileName) {
        if (videoFileName != null && videoFileName.contains(".")) {
            return videoFileName.substring(0, videoFileName.lastIndexOf(".")) + ".mp3";
        }
        return "audio.mp3";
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
