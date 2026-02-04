package com.mycompany.myapp.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mycompany.myapp.config.SiliconFlowConfig;
import java.io.IOException;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * SiliconFlow 语音转文字服务
 */
@Service
public class SiliconFlowSTTService {

    private static final Logger LOG = LoggerFactory.getLogger(SiliconFlowSTTService.class);

    private final OkHttpClient httpClient;
    private final SiliconFlowConfig config;
    private final ObjectMapper objectMapper;

    public SiliconFlowSTTService(OkHttpClient httpClient, SiliconFlowConfig config, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.config = config;
        this.objectMapper = objectMapper;
    }

    public String transcribeAudio(MultipartFile audioFile) throws IOException {
        String filename = audioFile.getOriginalFilename();
        long fileSize = audioFile.getSize();
        LOG.info("开始调用 STT API 转录: {} (大小: {} MB)", filename, String.format("%.2f", fileSize / 1024.0 / 1024.0));

        RequestBody requestBody = new MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "file",
                audioFile.getOriginalFilename(),
                RequestBody.create(audioFile.getBytes(), MediaType.parse(audioFile.getContentType()))
            )
            .addFormDataPart("model", config.getModel())
            .build();

        return sendTranscriptionRequest(requestBody);
    }

    public String transcribeAudio(byte[] audioData, String fileName) throws IOException {
        LOG.info("开始转录音频数据: {}, 大小: {} bytes", fileName, audioData.length);

        RequestBody requestBody = new MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", fileName, RequestBody.create(audioData, MediaType.parse("audio/mpeg")))
            .addFormDataPart("model", config.getModel())
            .build();

        return sendTranscriptionRequest(requestBody);
    }

    private String sendTranscriptionRequest(RequestBody requestBody) throws IOException {
        Request request = new Request.Builder()
            .url(config.getApiUrl())
            .addHeader("Authorization", "Bearer " + config.getApiKey())
            .post(requestBody)
            .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "Unknown error";
                LOG.error("STT API 调用失败: {} - {}", response.code(), errorBody);
                throw new IOException("STT API 调用失败: " + response.code() + " - " + errorBody);
            }

            String responseBody = response.body().string();
            LOG.debug("STT API 响应: {}", responseBody);

            JsonNode jsonNode = objectMapper.readTree(responseBody);
            String text = jsonNode.get("text").asText();

            LOG.info("转录完成，文本长度: {} 字符", text.length());
            return text;
        }
    }

    public String transcribeVideo(MultipartFile videoFile) throws IOException {
        LOG.info("开始从视频提取字幕: {}", videoFile.getOriginalFilename());
        return transcribeAudio(videoFile);
    }
}
