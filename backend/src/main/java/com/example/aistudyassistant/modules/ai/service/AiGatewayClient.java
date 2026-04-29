package com.example.aistudyassistant.modules.ai.service;

import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.ai.dto.AiChatMessage;
import com.example.aistudyassistant.modules.ai.dto.AiChatRequest;
import com.example.aistudyassistant.modules.ai.dto.AiChatResponse;
import com.example.aistudyassistant.modules.ai.entity.AiModelConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

@Component
public class AiGatewayClient {

    private static final Logger log = LoggerFactory.getLogger(AiGatewayClient.class);
    private static final int AI_CONNECT_TIMEOUT_SECONDS = 10;
    private static final int AI_READ_TIMEOUT_SECONDS = 60;
    private static final int AI_CHAT_MAX_ATTEMPTS = 2;
    private static final long AI_RETRY_BACKOFF_MILLIS = 300L;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public AiGatewayClient(RestClient.Builder restClientBuilder, ObjectMapper objectMapper) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(AI_CONNECT_TIMEOUT_SECONDS))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(AI_READ_TIMEOUT_SECONDS));
        this.restClient = restClientBuilder
                .requestFactory(requestFactory)
                .build();
        this.objectMapper = objectMapper;
    }

    public String chat(AiModelConfig config, String systemPrompt, String userPrompt) {
        List<AiChatMessage> messages = new ArrayList<>();
        messages.add(new AiChatMessage("user", userPrompt));
        return chat(config, systemPrompt, messages);
    }

    public String chat(AiModelConfig config, String systemPrompt, List<AiChatMessage> messages) {
        AiModelConfig validatedConfig = requireConfig(config);
        return executeChatWithRetry(() -> {
            AiChatResponse response = restClient.post()
                    .uri(buildChatUrl(validatedConfig.getBaseUrl()))
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + validatedConfig.getApiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(buildRequest(validatedConfig, systemPrompt, messages, false))
                    .retrieve()
                    .body(AiChatResponse.class);

            if (response == null || response.getChoices() == null || response.getChoices().isEmpty()) {
                throw new BusinessException(502, "AI服务返回为空");
            }
            AiChatResponse.Choice choice = response.getChoices().get(0);
            if (choice.getMessage() == null || !StringUtils.hasText(choice.getMessage().getContent())) {
                throw new BusinessException(502, "AI服务返回内容为空");
            }
            return choice.getMessage().getContent();
        }, validatedConfig);
    }

    public void streamChat(AiModelConfig config, String systemPrompt, List<AiChatMessage> messages, Consumer<String> chunkConsumer) {
        AiModelConfig validatedConfig = requireConfig(config);
        if (chunkConsumer == null) {
            throw new BusinessException("流式回调不能为空");
        }

        restClient.post()
                .uri(buildChatUrl(validatedConfig.getBaseUrl()))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validatedConfig.getApiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM, MediaType.APPLICATION_JSON)
                .body(buildRequest(validatedConfig, systemPrompt, messages, true))
                .exchange((request, response) -> {
                    try (InputStream inputStream = response.getBody();
                         BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                        if (inputStream == null) {
                            throw new BusinessException(502, "AI流式响应为空");
                        }
                        String line;
                        while ((line = reader.readLine()) != null) {
                            handleStreamLine(line, chunkConsumer);
                        }
                        return null;
                    } catch (IOException exception) {
                        log.error("读取 AI 流式响应失败，model={}", validatedConfig.getModelName(), exception);
                        throw new BusinessException(502, "读取AI流式响应失败");
                    }
                });
    }

    private String executeChatWithRetry(Supplier<String> supplier, AiModelConfig config) {
        for (int attempt = 1; attempt <= AI_CHAT_MAX_ATTEMPTS; attempt++) {
            try {
                return supplier.get();
            } catch (RestClientException exception) {
                if (attempt >= AI_CHAT_MAX_ATTEMPTS) {
                    log.error("AI 调用失败，model={}，attempt={}", config.getModelName(), attempt, exception);
                    throw new BusinessException(502, "AI服务暂时不可用，请稍后重试");
                }
                log.warn("AI 调用失败，准备重试，model={}，attempt={}", config.getModelName(), attempt, exception);
                sleepBeforeRetry();
            } catch (BusinessException exception) {
                if (!shouldRetry(exception) || attempt >= AI_CHAT_MAX_ATTEMPTS) {
                    throw exception;
                }
                log.warn("AI 调用返回异常，准备重试，model={}，attempt={}，code={}",
                        config.getModelName(), attempt, exception.getCode());
                sleepBeforeRetry();
            }
        }
        throw new BusinessException(502, "AI服务暂时不可用，请稍后重试");
    }

    private boolean shouldRetry(BusinessException exception) {
        return exception.getCode() != null && exception.getCode() >= 500;
    }

    private void sleepBeforeRetry() {
        try {
            Thread.sleep(AI_RETRY_BACKOFF_MILLIS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new BusinessException(500, "AI调用被中断");
        }
    }

    private void handleStreamLine(String line, Consumer<String> chunkConsumer) throws IOException {
        String trimmed = line == null ? "" : line.trim();
        if (!StringUtils.hasText(trimmed) || !trimmed.startsWith("data:")) {
            return;
        }
        String payload = trimmed.substring(5).trim();
        if (!StringUtils.hasText(payload) || "[DONE]".equals(payload)) {
            return;
        }

        JsonNode root = objectMapper.readTree(payload);
        JsonNode choices = root.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            return;
        }
        JsonNode firstChoice = choices.get(0);
        JsonNode delta = firstChoice.path("delta");
        String content = delta.path("content").asText(null);
        if (StringUtils.hasText(content)) {
            chunkConsumer.accept(content);
            return;
        }
        JsonNode contentArray = delta.path("content");
        if (contentArray.isArray()) {
            for (JsonNode item : contentArray) {
                String text = item.path("text").asText(null);
                if (StringUtils.hasText(text)) {
                    chunkConsumer.accept(text);
                }
            }
        }
    }

    private AiModelConfig requireConfig(AiModelConfig config) {
        if (config == null) {
            throw new BusinessException("AI配置不存在");
        }
        return config;
    }

    private AiChatRequest buildRequest(AiModelConfig config, String systemPrompt, List<AiChatMessage> messages, boolean stream) {
        if (!StringUtils.hasText(systemPrompt)) {
            throw new BusinessException("系统提示词不能为空");
        }
        if (messages == null || messages.isEmpty()) {
            throw new BusinessException("消息不能为空");
        }

        List<AiChatMessage> payloadMessages = new ArrayList<>();
        payloadMessages.add(new AiChatMessage("system", systemPrompt));
        payloadMessages.addAll(messages);

        AiChatRequest request = new AiChatRequest();
        request.setModel(config.getModelName());
        request.setTemperature(config.getTemperature());
        request.setMaxTokens(config.getMaxTokens());
        request.setMessages(payloadMessages);
        request.setStream(stream);
        return request;
    }

    private String buildChatUrl(String baseUrl) {
        String normalized = baseUrl == null ? "" : baseUrl.trim();
        if (!StringUtils.hasText(normalized)) {
            throw new BusinessException("AI配置中的baseUrl不能为空");
        }
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        if (normalized.endsWith("/chat/completions")) {
            return normalized;
        }
        if (normalized.endsWith("/v1")) {
            return normalized + "/chat/completions";
        }
        return normalized + "/v1/chat/completions";
    }
}
