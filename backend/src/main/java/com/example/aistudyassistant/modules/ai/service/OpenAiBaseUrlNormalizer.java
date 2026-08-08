package com.example.aistudyassistant.modules.ai.service;

import com.example.aistudyassistant.common.BusinessException;
import org.springframework.util.StringUtils;

/**
 * 归一化 baseUrl 为 OpenAI SDK 需要的根地址（SDK 会自行追加 {@code /chat/completions} 或
 * {@code /embeddings}）。聊天模型工厂与 embedding 模型工厂共用同一份归一化规则，避免两处各自
 * 实现后行为悄悄分叉。
 *
 * <p>兼容库中已有配置的写法，保证升级后指向的实际端点不变：
 * <ul>
 *   <li>{@code https://api.deepseek.com} → 追加 {@code /v1}</li>
 *   <li>{@code https://api.deepseek.com/v1} → 原样保留</li>
 *   <li>{@code https://open.bigmodel.cn/api/paas/v4/chat/completions} → 去掉尾部路径</li>
 *   <li>{@code https://open.bigmodel.cn/api/paas/v4} → 原样保留（智谱用 {@code v4} 本身当版本号，
 *       不是 OpenAI 的 {@code /v1} 规范，误加 {@code /v1} 会变成不存在的
 *       {@code .../v4/v1/embeddings} 而 404）</li>
 * </ul>
 * 第三种写法是智谱等非 {@code /v1} 路径供应商在旧实现下的唯一可用写法，必须保留支持。
 */
final class OpenAiBaseUrlNormalizer {

    private static final java.util.regex.Pattern VERSION_SUFFIX = java.util.regex.Pattern.compile("/v\\d+$");

    private OpenAiBaseUrlNormalizer() {
    }

    static String normalize(String baseUrl) {
        String normalized = baseUrl == null ? "" : baseUrl.trim();
        if (!StringUtils.hasText(normalized)) {
            throw new BusinessException("AI配置中的baseUrl不能为空");
        }
        normalized = stripTrailingSlash(normalized);
        if (normalized.endsWith("/chat/completions")) {
            return stripTrailingSlash(normalized.substring(0, normalized.length() - "/chat/completions".length()));
        }
        if (VERSION_SUFFIX.matcher(normalized).find()) {
            return normalized;
        }
        return normalized + "/v1";
    }

    private static String stripTrailingSlash(String value) {
        String normalized = value;
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }
}
