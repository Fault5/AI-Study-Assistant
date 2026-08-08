package com.example.aistudyassistant.modules.ai.service;

import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.ai.entity.AiModelConfig;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingOptions;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 按数据库中的 {@link AiModelConfig} 动态构建 RAG 检索用的 {@link EmbeddingModel}。
 *
 * <p>复用同一供应商的 baseUrl/apiKey，只需额外的 {@code embeddingModel} 字段区分聊天模型与
 * embedding 模型（例如通义千问聊天用 qwen-turbo，embedding 用 text-embedding-v3）。
 * 该字段为空表示当前启用的配置不支持文档检索，此时明确抛错而不是静默降级，
 * 避免管理员误以为 RAG 已生效。
 */
@Component
public class AiEmbeddingModelFactory {

    private final Cache<String, EmbeddingModel> modelCache = Caffeine.newBuilder()
            .maximumSize(8)
            .build();

    public EmbeddingModel resolve(AiModelConfig config) {
        AiModelConfig validated = requireConfig(config);
        return modelCache.get(fingerprint(validated), key -> build(validated));
    }

    /**
     * 与 {@link #fingerprint(AiModelConfig)} 保持一致的公开版本，供 {@link AiVectorStoreFactory}
     * 用同一份指纹决定向量库文件的持久化路径——只要 embedding 相关配置不变，向量库文件就不变，
     * 索引过的文档在管理员调整聊天参数（如 temperature）后依然可用。
     */
    public String embeddingFingerprint(AiModelConfig config) {
        return fingerprint(requireConfig(config));
    }

    private EmbeddingModel build(AiModelConfig config) {
        OpenAiEmbeddingOptions options = OpenAiEmbeddingOptions.builder()
                .baseUrl(OpenAiBaseUrlNormalizer.normalize(resolveEmbeddingBaseUrl(config)))
                .apiKey(resolveEmbeddingApiKey(config))
                .model(config.getEmbeddingModel())
                .build();
        return OpenAiEmbeddingModel.builder().options(options).build();
    }

    /**
     * 只包含影响 embedding 结果的字段：同一份文本，baseUrl/apiKey/模型任一变化都可能产生
     * 不可比较的向量空间，因此都要纳入指纹；temperature/maxTokens 等纯聊天参数与此无关。
     */
    private String fingerprint(AiModelConfig config) {
        return String.join("|",
                resolveEmbeddingBaseUrl(config),
                resolveEmbeddingApiKey(config),
                String.valueOf(config.getEmbeddingModel()));
    }

    /**
     * embedding 供应商常常与聊天供应商不同（例如聊天用 DeepSeek、embedding 用智谱 GLM，
     * 因为 DeepSeek 不提供 embedding 接口）。{@code embeddingBaseUrl} 未填时才复用
     * {@code baseUrl}，避免要求管理员在同供应商场景下重复填写。
     */
    private String resolveEmbeddingBaseUrl(AiModelConfig config) {
        return StringUtils.hasText(config.getEmbeddingBaseUrl())
                ? config.getEmbeddingBaseUrl()
                : config.getBaseUrl();
    }

    private String resolveEmbeddingApiKey(AiModelConfig config) {
        return StringUtils.hasText(config.getEmbeddingApiKey())
                ? config.getEmbeddingApiKey()
                : config.getApiKey();
    }

    private AiModelConfig requireConfig(AiModelConfig config) {
        if (config == null) {
            throw new BusinessException("AI配置不存在");
        }
        if (!StringUtils.hasText(config.getEmbeddingModel())) {
            throw new BusinessException(400, "当前启用的 AI 配置未设置 embedding 模型，请先在后台「AI 模型配置」中补充后再使用文档检索");
        }
        return config;
    }
}
