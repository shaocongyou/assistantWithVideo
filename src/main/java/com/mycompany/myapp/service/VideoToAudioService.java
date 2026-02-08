package com.mycompany.myapp.service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import ws.schild.jave.Encoder;
import ws.schild.jave.EncoderException;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.encode.ArgType;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingArgument;
import ws.schild.jave.encode.EncodingAttributes;
import ws.schild.jave.encode.SimpleArgument;

/**
 * 视频转音频服务
 * 使用 JAVE2 库提取视频中的音频
 */
@Service
public class VideoToAudioService {

    private static final Logger LOG = LoggerFactory.getLogger(VideoToAudioService.class);
    private static final List<EncodingArgument> QUIET_FFMPEG_OPTIONS = Collections.singletonList(
        new SimpleArgument(ArgType.GLOBAL, attrs -> Stream.of("-loglevel", "error", "-nostats"))
    );

    @Value("${spring.servlet.multipart.location:${java.io.tmpdir}}")
    private String tempDirectory;

    public byte[] extractAudio(byte[] videoData, String originalFileName) throws IOException {
        LOG.info("开始从视频提取音频: {}", originalFileName);

        Path tempVideoPath = createTempFileInConfiguredDir("video_", getFileExtension(originalFileName));
        try {
            Files.write(tempVideoPath, videoData);
            return extractAudio(tempVideoPath, originalFileName);
        } finally {
            try {
                Files.deleteIfExists(tempVideoPath);
            } catch (IOException e) {
                LOG.warn("清理临时文件失败", e);
            }
        }
    }

    public byte[] extractAudio(Path videoPath, String originalFileName) throws IOException {
        LOG.info("开始从视频文件提取音频: {}", originalFileName);

        Path tempAudioPath = createTempFileInConfiguredDir("audio_", ".mp3");

        try {
            File videoFile = videoPath.toFile();
            File audioFile = tempAudioPath.toFile();

            AudioAttributes audio = new AudioAttributes();
            audio.setCodec("libmp3lame");
            audio.setBitRate(128000);
            audio.setChannels(2);
            audio.setSamplingRate(44100);

            EncodingAttributes attrs = new EncodingAttributes();
            attrs.setOutputFormat("mp3");
            attrs.setAudioAttributes(audio);

            Encoder encoder = new Encoder();
            MultimediaObject source = new MultimediaObject(videoFile);
            encoder.encode(Collections.singletonList(source), audioFile, attrs, null, QUIET_FFMPEG_OPTIONS);

            byte[] audioData = Files.readAllBytes(tempAudioPath);
            LOG.info("音频提取成功，大小: {} bytes", audioData.length);

            return audioData;
        } catch (EncoderException e) {
            LOG.error("视频转音频失败", e);
            throw new IOException("Failed to extract audio from video: " + e.getMessage(), e);
        } finally {
            try {
                Files.deleteIfExists(tempAudioPath);
            } catch (IOException e) {
                LOG.warn("清理临时文件失败", e);
            }
        }
    }

    private String getFileExtension(String fileName) {
        if (fileName != null && fileName.contains(".")) {
            return fileName.substring(fileName.lastIndexOf("."));
        }
        return ".mp4";
    }

    private Path createTempFileInConfiguredDir(String prefix, String suffix) throws IOException {
        Path dir = Path.of(tempDirectory);
        Files.createDirectories(dir);
        return Files.createTempFile(dir, prefix, suffix);
    }
}
