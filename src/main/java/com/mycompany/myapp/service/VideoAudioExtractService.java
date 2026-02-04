package com.mycompany.myapp.service;

import com.mycompany.myapp.service.dto.SubtitleDTO;
import com.mycompany.myapp.service.dto.VideoDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 异步视频处理服务
 * 用户上传视频后，异步完成：提取音频 → 上传音频 → 提取字幕
 */
@Service
public class VideoAudioExtractService {

    private static final Logger LOG = LoggerFactory.getLogger(VideoAudioExtractService.class);

    private final R2StorageService r2StorageService;
    private final VideoToAudioService videoToAudioService;
    private final VideoService videoService;
    private final SiliconFlowSTTService sttService;
    private final SubtitleService subtitleService;

    public VideoAudioExtractService(
        R2StorageService r2StorageService,
        VideoToAudioService videoToAudioService,
        VideoService videoService,
        SiliconFlowSTTService sttService,
        SubtitleService subtitleService
    ) {
        this.r2StorageService = r2StorageService;
        this.videoToAudioService = videoToAudioService;
        this.videoService = videoService;
        this.sttService = sttService;
        this.subtitleService = subtitleService;
    }

    @Async
    public void extractAndUploadAudioAsync(Long videoId, byte[] videoData, String originalFileName) {
        LOG.info("开始异步处理视频，视频 ID: {}, 文件名: {}", videoId, originalFileName);

        try {
            LOG.info("步骤1: 开始提取音频...");
            byte[] audioData = videoToAudioService.extractAudio(videoData, originalFileName);
            LOG.info("音频提取完成，大小: {} MB", String.format("%.2f", audioData.length / 1024.0 / 1024.0));

            LOG.info("步骤2: 上传音频到 R2...");
            String audioFileName = getAudioFileName(originalFileName);
            String audioFilePath = r2StorageService.uploadBytes(audioData, audioFileName, "audio/mpeg");
            LOG.info("音频上传成功: {}", audioFilePath);

            LOG.info("步骤3: 开始提取字幕...");
            String subtitle = sttService.transcribeAudio(audioData, audioFileName);
            LOG.info("字幕提取完成，长度: {} 字符", subtitle.length());

            LOG.info("步骤4: 更新数据库记录...");
            VideoDTO video = videoService.findOne(videoId).orElseThrow(() -> new RuntimeException("视频不存在: " + videoId));
            video.setStatus("READY");
            videoService.update(video);

            LOG.info("步骤5: 保存字幕到数据库...");
            SubtitleDTO subtitleDTO = new SubtitleDTO();
            subtitleDTO.setContent(subtitle);
            subtitleDTO.setVideo(video);
            subtitleService.save(subtitleDTO);

            LOG.info("视频处理完成，视频 ID: {}", videoId);
        } catch (Exception e) {
            LOG.error("视频处理失败，视频 ID: {}", videoId, e);
            try {
                VideoDTO video = videoService.findOne(videoId).orElse(null);
                if (video != null) {
                    video.setStatus("PROCESS_FAILED");
                    videoService.update(video);
                }
            } catch (Exception ex) {
                LOG.error("更新视频状态失败", ex);
            }
        }
    }

    private String getAudioFileName(String videoFileName) {
        if (videoFileName != null && videoFileName.contains(".")) {
            return videoFileName.substring(0, videoFileName.lastIndexOf(".")) + ".mp3";
        }
        return "audio.mp3";
    }
}
