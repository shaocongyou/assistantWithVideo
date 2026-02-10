package com.mycompany.myapp.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.mycompany.myapp.config.OpenAIConfig;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * OpenAI 兼容 API 服务
 * 支持 OpenAI、SiliconFlow、DeepSeek、NVIDIA 等兼容 OpenAI 格式的 API
 */
@Service
public class OpenAIService {

    private static final Logger LOG = LoggerFactory.getLogger(OpenAIService.class);
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    private final OkHttpClient httpClient;
    private final OpenAIConfig config;
    private final ObjectMapper objectMapper;

    public OpenAIService(OkHttpClient httpClient, OpenAIConfig config, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.config = config;
        this.objectMapper = objectMapper;
    }

    /**
     * 简单对话 - 单轮问答
     */
    public String chat(String userMessage) throws IOException {
        return chat(userMessage, null);
    }

    /**
     * 带系统提示的对话
     */
    public String chat(String userMessage, String systemPrompt) throws IOException {
        List<Message> messages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            messages.add(new Message("system", systemPrompt));
        }
        messages.add(new Message("user", userMessage));
        return chatWithMessages(messages);
    }

    /**
     * 多轮对话
     */
    public String chatWithMessages(List<Message> messages) throws IOException {
        return chatWithMessages(messages, config.getModel(), config.getMaxTokens(), config.getTemperature(), false);
    }

    /**
     * 完整参数的对话
     */
    public String chatWithMessages(List<Message> messages, String model, int maxTokens, double temperature, boolean enableThinking)
        throws IOException {
        LOG.info("调用 AI API: model={}, messages={}, thinking={}", model, messages.size(), enableThinking);

        ObjectNode requestBody = buildBaseRequestBody(model, maxTokens, temperature, enableThinking);

        ArrayNode messagesArray = requestBody.putArray("messages");
        for (Message msg : messages) {
            ObjectNode msgNode = messagesArray.addObject();
            msgNode.put("role", msg.getRole());
            msgNode.put("content", msg.getContent());
        }

        return executeChatRequest(requestBody);
    }

    /**
     * 图文问答（OpenAI 兼容 message content array 格式）
     */
    public String chatWithVision(String userMessage, String systemPrompt, List<String> imageUrls) throws IOException {
        ObjectNode requestBody = buildBaseRequestBody(config.getModel(), config.getMaxTokens(), config.getTemperature(), false);
        ArrayNode messagesArray = requestBody.putArray("messages");

        if (StringUtils.hasText(systemPrompt)) {
            ObjectNode systemNode = messagesArray.addObject();
            systemNode.put("role", "system");
            systemNode.put("content", systemPrompt);
        }

        ObjectNode userNode = messagesArray.addObject();
        userNode.put("role", "user");
        ArrayNode contentArray = userNode.putArray("content");

        ObjectNode textPart = contentArray.addObject();
        textPart.put("type", "text");
        textPart.put("text", userMessage);

        if (imageUrls != null) {
            for (String imageUrl : imageUrls) {
                if (!StringUtils.hasText(imageUrl)) {
                    continue;
                }
                ObjectNode imagePart = contentArray.addObject();
                imagePart.put("type", "image_url");
                ObjectNode imageUrlNode = imagePart.putObject("image_url");
                imageUrlNode.put("url", imageUrl);
            }
        }

        LOG.info("调用 AI 图文问答: images={}", imageUrls == null ? 0 : imageUrls.size());
        return executeChatRequest(requestBody);
    }

    private ObjectNode buildBaseRequestBody(String model, int maxTokens, double temperature, boolean enableThinking) {
        ObjectNode requestBody = objectMapper.createObjectNode();
        requestBody.put("model", model);
        requestBody.put("max_tokens", maxTokens);
        requestBody.put("temperature", temperature);
        requestBody.put("top_p", 1.0);
        requestBody.put("stream", false);

        if (enableThinking) {
            ObjectNode chatTemplateKwargs = requestBody.putObject("chat_template_kwargs");
            chatTemplateKwargs.put("thinking", true);
        }
        return requestBody;
    }

    private String executeChatRequest(ObjectNode requestBody) throws IOException {
        String jsonBody = objectMapper.writeValueAsString(requestBody);
        LOG.debug("请求体: {}", jsonBody);

        Request request = new Request.Builder()
            .url(config.getApiUrl())
            .addHeader("Authorization", "Bearer " + config.getApiKey())
            .addHeader("Content-Type", "application/json")
            .post(RequestBody.create(jsonBody, JSON))
            .build();

        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = response.body() != null ? response.body().string() : "";

            if (!response.isSuccessful()) {
                LOG.error("AI API 调用失败: {} - {}", response.code(), responseBody);
                throw new IOException("AI API 调用失败: " + response.code() + " - " + responseBody);
            }

            JsonNode jsonNode = objectMapper.readTree(responseBody);
            String content = jsonNode.path("choices").path(0).path("message").path("content").asText();

            LOG.info("AI 回复长度: {} 字符", content.length());
            return content;
        }
    }

    public static class Message {

        private String role;
        private String content;

        public Message() {}

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }
}
