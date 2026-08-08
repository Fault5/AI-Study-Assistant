package com.example.aistudyassistant.modules.ai.service;

import com.example.aistudyassistant.common.BusinessException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.function.Supplier;

/**
 * AI 返回内容的 JSON 提取与解析工具。
 * <p>
 * 统一处理 AI 常见的"脏输出"问题（Markdown 代码块、前缀说明文字、尾部换行等），
 * 并在首次解析失败时自动重调 AI 接口重试一次。
 */
@Component
public class AiJsonParser {

    private static final Logger log = LoggerFactory.getLogger(AiJsonParser.class);

    private final ObjectMapper objectMapper;

    public AiJsonParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 从 AI 原始输出中提取 JSON 字符串。
     * <p>
     * 处理顺序：
     * 1. 去除 ```json ... ``` 或 ``` ... ``` 代码块包裹
     * 2. 定位最外层 { } 范围（兼容前缀说明文字）
     * 3. 若找不到完整 {} 则返回清洗后的原文，交由调用方决策
     */
    public String extractJson(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "";
        }
        String s = raw.trim();

        // 1. 剥离 markdown 代码块（```json ... ``` 或 ``` ... ```）
        if (s.startsWith("```")) {
            s = s.replaceFirst("^```(?:json)?\\s*\\n?", "");
            // 去掉末尾的 ```（可能在中间某行）
            int endMark = s.lastIndexOf("```");
            if (endMark >= 0) {
                s = s.substring(0, endMark);
            }
            s = s.trim();
        }

        // 2. 定位最外层 { }：跳过字符串字面量与转义，做括号配平，
        //    避免模型在 JSON 后的说明文字里带花括号（如"见图{1}"）时截取出非法片段
        int start = s.indexOf('{');
        if (start >= 0) {
            int depth = 0;
            boolean inString = false;
            boolean escaped = false;
            for (int i = start; i < s.length(); i++) {
                char ch = s.charAt(i);
                if (inString) {
                    if (escaped) {
                        escaped = false;
                    } else if (ch == '\\') {
                        escaped = true;
                    } else if (ch == '"') {
                        inString = false;
                    }
                    continue;
                }
                if (ch == '"') {
                    inString = true;
                } else if (ch == '{') {
                    depth++;
                } else if (ch == '}') {
                    depth--;
                    if (depth == 0) {
                        return s.substring(start, i + 1).trim();
                    }
                }
            }
        }

        // 3. 找不到完整 JSON 对象，原样返回（可能本身就是合法 JSON）
        return s;
    }

    /**
     * 解析 AI 返回内容为指定类型，失败时调用 retrySupplier 重试一次。
     *
     * @param raw           AI 原始输出
     * @param type          目标类型
     * @param retrySupplier 重试时重新调 AI 的供应商（返回新的原始内容）
     * @param errorMsg      两次均失败时抛出的错误信息
     */
    public <T> T parseWithRetry(String raw, Class<T> type, Supplier<String> retrySupplier, String errorMsg) {
        String json = extractJson(raw);
        try {
            return objectMapper.readValue(json, type);
        } catch (Exception firstEx) {
            log.warn("AI JSON 首次解析失败（{}），准备重试。原因：{}", errorMsg, firstEx.getMessage());
        }

        // 重试：重新调 AI 接口
        try {
            String retryRaw = retrySupplier.get();
            String retryJson = extractJson(retryRaw);
            return objectMapper.readValue(retryJson, type);
        } catch (Exception retryEx) {
            log.error("AI JSON 重试解析仍失败（{}）：{}", errorMsg, retryEx.getMessage());
            throw new BusinessException(500, errorMsg);
        }
    }

    /**
     * 泛型版本，使用 TypeReference 解析复杂泛型类型。
     */
    public <T> T parseWithRetry(String raw, TypeReference<T> typeRef, Supplier<String> retrySupplier, String errorMsg) {
        String json = extractJson(raw);
        try {
            return objectMapper.readValue(json, typeRef);
        } catch (Exception firstEx) {
            log.warn("AI JSON 首次解析失败（{}），准备重试。原因：{}", errorMsg, firstEx.getMessage());
        }

        try {
            String retryRaw = retrySupplier.get();
            String retryJson = extractJson(retryRaw);
            return objectMapper.readValue(retryJson, typeRef);
        } catch (Exception retryEx) {
            log.error("AI JSON 重试解析仍失败（{}）：{}", errorMsg, retryEx.getMessage());
            throw new BusinessException(500, errorMsg);
        }
    }
}
