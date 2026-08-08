package com.example.aistudyassistant.modules.ai.service;

import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.ai.entity.AiModelConfig;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * 按数据库中的 {@link AiModelConfig} 动态构建 {@link ChatClient}。
 *
 * <p>后台可随时切换模型供应商与参数，这里以配置内容作为缓存键：配置变更后指纹随之变化，
 * 自动使用新实例，无需重启应用，也无需手工失效缓存。
 */
@Component
public class AiChatClientFactory {

    /** 与旧网关保持一致的重试次数（共 2 次尝试）。 */
    private static final int MAX_RETRIES = 2;

    /** 出题、批改等长文本生成耗时较久，超时放宽到 120s（SSE 连接上限为 300s）。 */
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(120);

    /** 流式对话可能持续很久（长回答/思考型模型），使用 SSE 上限 300s。 */
    private static final Duration STREAM_TIMEOUT = Duration.ofSeconds(300);

    private final Cache<String, ChatClient> clientCache = Caffeine.newBuilder()
            .maximumSize(16)
            .build();
    private final Cache<String, ChatClient> streamClientCache = Caffeine.newBuilder()
            .maximumSize(16)
            .build();

    public ChatClient resolve(AiModelConfig config) {
        AiModelConfig validated = requireConfig(config);
        return clientCache.get(fingerprint(validated), key -> build(validated, REQUEST_TIMEOUT));
    }

    public ChatClient resolveStream(AiModelConfig config) {
        AiModelConfig validated = requireConfig(config);
        return streamClientCache.get(fingerprint(validated), key -> build(validated, STREAM_TIMEOUT));
    }

    private ChatClient build(AiModelConfig config, Duration timeout) {
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .baseUrl(OpenAiBaseUrlNormalizer.normalize(config.getBaseUrl()))
                .apiKey(config.getApiKey())
                .model(config.getModelName())
                .temperature(toDouble(config.getTemperature()))
                .maxTokens(config.getMaxTokens())
                .timeout(timeout)
                .maxRetries(MAX_RETRIES)
                .build();
        return ChatClient.create(OpenAiChatModel.builder().options(options).build());
    }

    /**
     * 缓存键只包含影响连接与生成行为的字段，备注、时间等改动不会导致重建。
     */
    private String fingerprint(AiModelConfig config) {
        return String.join("|",
                String.valueOf(config.getId()),
                String.valueOf(config.getBaseUrl()),
                String.valueOf(config.getApiKey()),
                String.valueOf(config.getModelName()),
                String.valueOf(config.getTemperature()),
                String.valueOf(config.getMaxTokens()));
    }

    private Double toDouble(BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }

    private AiModelConfig requireConfig(AiModelConfig config) {
        if (config == null) {
            throw new BusinessException("AI配置不存在");
        }
        return config;
    }
}
