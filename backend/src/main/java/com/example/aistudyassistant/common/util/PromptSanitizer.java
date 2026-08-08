package com.example.aistudyassistant.common.util;

/**
 * AI prompt 注入防护工具类
 */
public final class PromptSanitizer {

    private static final int MAX_INPUT_LENGTH = 2000;

    private PromptSanitizer() {}

    /**
     * 将用户输入包裹在安全分隔符中，防止 prompt 注入
     */
    public static String sanitize(String userInput) {
        if (userInput == null) return "";
        String truncated = userInput.length() > MAX_INPUT_LENGTH
                ? userInput.substring(0, MAX_INPUT_LENGTH) + "...(已截断)"
                : userInput;
        // 转义可能破坏 prompt 结构的字符
        truncated = truncated.replace("\\", "\\\\")
                             .replace("\"", "\\\"")
                             .replace("${", "\\${");
        return "[用户输入开始]\n" + truncated + "\n[用户输入结束]";
    }
}
