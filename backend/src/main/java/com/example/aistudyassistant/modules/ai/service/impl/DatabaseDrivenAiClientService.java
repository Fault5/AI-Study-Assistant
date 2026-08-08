package com.example.aistudyassistant.modules.ai.service.impl;

import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.common.util.PromptSanitizer;
import com.example.aistudyassistant.modules.ai.dto.AiChatMessage;
import com.example.aistudyassistant.modules.ai.service.AiChatClientFactory;
import com.example.aistudyassistant.modules.ai.service.AiClientService;
import com.example.aistudyassistant.modules.ai.service.AiConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

@Service
public class DatabaseDrivenAiClientService implements AiClientService {

    private static final Logger log = LoggerFactory.getLogger(DatabaseDrivenAiClientService.class);

    private static final String QA_SYSTEM_PROMPT = "你是一个面向大学生的AI学习助手，请基于用户问题给出准确、清晰、结构化的中文回答。";
    private static final String EXERCISE_JSON_SYSTEM_PROMPT = "你是一个结构化出题助手。你只能输出合法JSON，不能输出Markdown代码块，不能输出任何解释说明，不能省略字段。";
    private static final String ESSAY_EVALUATION_SYSTEM_PROMPT = "你是一个结构化判题助手。你只能输出合法JSON，不能输出Markdown代码块，不能输出任何额外解释。";
    private static final String WRONG_ANALYSIS_SYSTEM_PROMPT = "你是一个错题讲解助手，请围绕错误原因、正确思路和举一反三建议进行中文解析。";
    private static final String SUMMARY_SYSTEM_PROMPT = "你是一个学习总结助手，请根据学习记录输出中文总结、优势、问题和改进建议。";
    private static final String KNOWLEDGE_POINTS_JSON_SYSTEM_PROMPT = "你是一个课程大纲整理助手。你只能输出合法JSON，不能输出Markdown代码块，不能输出任何解释说明。";

    private final AiConfigService aiConfigService;
    private final AiChatClientFactory chatClientFactory;

    public DatabaseDrivenAiClientService(AiConfigService aiConfigService, AiChatClientFactory chatClientFactory) {
        this.aiConfigService = aiConfigService;
        this.chatClientFactory = chatClientFactory;
    }

    @Override
    public String chat(String question) {
        return call(QA_SYSTEM_PROMPT, List.of(new AiChatMessage("user", question)));
    }

    @Override
    public String chatWithContext(String systemPrompt, List<AiChatMessage> messages) {
        return call(systemPrompt, messages);
    }

    @Override
    public void streamChatWithContext(String systemPrompt, List<AiChatMessage> messages, Consumer<String> chunkConsumer) {
        if (chunkConsumer == null) {
            throw new BusinessException("流式回调不能为空");
        }
        List<Message> promptMessages = buildPromptMessages(systemPrompt, messages);
        try (Stream<String> chunks = currentStreamClient().prompt()
                .messages(promptMessages)
                .stream()
                .content()
                .toStream()) {
            chunks.forEach(chunkConsumer);
        } catch (BusinessException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            log.error("AI 流式调用失败", exception);
            throw new BusinessException(502, "AI流式服务暂时不可用，请稍后重试");
        }
    }

    @Override
    public String inferSubjectName(String content) {
        String prompt = "请根据用户问题判断最可能的学科名称。只能输出一个简短学科名；如果无法判断，只输出UNKNOWN。\n问题：" + PromptSanitizer.sanitize(content);
        return normalizeSingleLine(call("你是学科归类助手，只能输出一个学科名称或UNKNOWN。", List.of(new AiChatMessage("user", prompt))));
    }

    @Override
    public String inferKnowledgePoint(String subjectName, String content) {
        String prompt = "已知学科：" + PromptSanitizer.sanitize(subjectName) + "。\n请从用户问题中提取一个最核心的知识点名称。只能输出一个简短知识点名称；如果无法判断，只输出UNKNOWN。\n问题：" + PromptSanitizer.sanitize(content);
        return normalizeSingleLine(call("你是知识点提取助手，只能输出一个知识点名称或UNKNOWN。", List.of(new AiChatMessage("user", prompt))));
    }

    @Override
    public String buildExercisePaper(String subjectName, String topic, String questionType, String difficulty, Integer count) {
        String prompt = "请生成一份练习JSON。\n"
                + "约束：\n"
                + "1. 仅生成一种题型，题型必须与给定题型一致。\n"
                + "2. 数量必须严格等于给定数量。\n"
                + "3. 只能输出JSON对象，禁止输出```json、解释文字、备注。\n"
                + "4. 选择题必须提供4个选项，label 只能是A/B/C/D。\n"
                + "5. 判断题 correctAnswer 只能是\"正确\"或\"错误\"。\n"
                + "6. 填空题 correctAnswer 应为简洁标准答案。\n"
                + "7. 简答题必须提供 referenceAnswer，analysis 可为空字符串。\n"
                + "8. 客观题和填空题必须提供 correctAnswer 和 analysis。\n\n"
                + "输入参数：\n"
                + "学科=" + PromptSanitizer.sanitize(subjectName) + "\n"
                + "知识点=" + PromptSanitizer.sanitize(topic) + "\n"
                + "题型=" + PromptSanitizer.sanitize(questionType) + "\n"
                + "难度=" + PromptSanitizer.sanitize(difficulty) + "\n"
                + "数量=" + count + "\n\n"
                + "JSON结构如下：\n"
                + "{\n"
                + "  \"questionCount\": " + count + ",\n"
                + "  \"questions\": [\n"
                + "    {\n"
                + "      \"index\": 1,\n"
                + "      \"type\": \"" + questionType + "\",\n"
                + "      \"stem\": \"题干\",\n"
                + "      \"options\": [{\"label\":\"A\",\"content\":\"选项内容\"}],\n"
                + "      \"correctAnswer\": \"标准答案\",\n"
                + "      \"analysis\": \"解析\",\n"
                + "      \"referenceAnswer\": \"参考答案\"\n"
                + "    }\n"
                + "  ]\n"
                + "}\n"
                + "字段要求：选择题必须包含 options/correctAnswer/analysis；判断题必须包含 correctAnswer/analysis；填空题必须包含 correctAnswer/analysis；简答题必须包含 referenceAnswer，可额外给 analysis。";
        return call(EXERCISE_JSON_SYSTEM_PROMPT, List.of(new AiChatMessage("user", prompt)));
    }

    @Override
    public String evaluateEssayAnswer(String subjectName,
                                      String topic,
                                      String difficulty,
                                      String stem,
                                      String referenceAnswer,
                                      String studentAnswer) {
        String prompt = "请根据题目、参考答案和学生答案进行评分，只能输出JSON。\n"
                + "评分范围：0-100。\n"
                + "correct 表示是否达标，60分及以上返回 true，否则返回 false。\n"
                + "comment 用一句话概括评价，analysis 给出具体优缺点和改进建议。\n\n"
                + "题目：" + PromptSanitizer.sanitize(stem) + "\n"
                + "学科：" + PromptSanitizer.sanitize(subjectName) + "\n"
                + "知识点：" + PromptSanitizer.sanitize(topic) + "\n"
                + "难度：" + PromptSanitizer.sanitize(difficulty) + "\n"
                + "参考答案：" + PromptSanitizer.sanitize(referenceAnswer) + "\n"
                + "学生答案：" + PromptSanitizer.sanitize(studentAnswer) + "\n\n"
                + "输出格式：{\"score\":85,\"correct\":true,\"comment\":\"评价\",\"analysis\":\"详细评价\"}";
        return call(ESSAY_EVALUATION_SYSTEM_PROMPT, List.of(new AiChatMessage("user", prompt)));
    }

    @Override
    public String analyzeWrongQuestion(String stem, String userAnswer, String correctAnswer) {
        String prompt = "题目：" + PromptSanitizer.sanitize(stem) + "\n用户答案：" + PromptSanitizer.sanitize(userAnswer) + "\n正确答案：" + PromptSanitizer.sanitize(correctAnswer) + "\n请生成错题解析。";
        return call(WRONG_ANALYSIS_SYSTEM_PROMPT, List.of(new AiChatMessage("user", prompt)));
    }

    @Override
    public String summarize(String content) {
        return call(SUMMARY_SYSTEM_PROMPT, List.of(new AiChatMessage("user", content)));
    }

    @Override
    public String generateKnowledgePoints(String subjectName) {
        String prompt = "请列出「" + PromptSanitizer.sanitize(subjectName) + "」课程最常见、最核心的知识点（考点）名称。\n"
                + "约束：\n"
                + "1. 数量 15~25 个。\n"
                + "2. 名称简洁，不超过 12 个汉字，不要包含“第一章”“第1节”这类章节序号。\n"
                + "3. 彼此不重复、不包含“复习”“综合”等非具体考点。\n"
                + "4. 只能输出JSON对象，禁止输出```json、解释文字、备注。\n\n"
                + "JSON结构如下：\n"
                + "{\n"
                + "  \"points\": [\"知识点1\", \"知识点2\"]\n"
                + "}";
        return call(KNOWLEDGE_POINTS_JSON_SYSTEM_PROMPT, List.of(new AiChatMessage("user", prompt)));
    }

    private String call(String systemPrompt, List<AiChatMessage> messages) {
        List<Message> promptMessages = buildPromptMessages(systemPrompt, messages);
        String content;
        try {
            content = currentClient().prompt()
                    .messages(promptMessages)
                    .call()
                    .content();
        } catch (BusinessException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            log.error("AI 调用失败", exception);
            throw new BusinessException(502, "AI服务暂时不可用，请稍后重试");
        }
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(502, "AI服务返回内容为空");
        }
        return content;
    }

    private ChatClient currentClient() {
        return chatClientFactory.resolve(aiConfigService.getEnabledConfig());
    }

    private ChatClient currentStreamClient() {
        return chatClientFactory.resolveStream(aiConfigService.getEnabledConfig());
    }

    /**
     * 构造 Spring AI 消息列表。
     *
     * <p>这里刻意直接构造 {@link Message} 对象，而不使用 {@code prompt().system(text)/user(text)}：
     * 后者会将文本交给模板引擎渲染，而出题、判题等提示词中包含大量 JSON 花括号，
     * 会被误认为模板占位符。构造好的 Message 不参与渲染，可原样送达模型。
     */
    private List<Message> buildPromptMessages(String systemPrompt, List<AiChatMessage> messages) {
        if (!StringUtils.hasText(systemPrompt)) {
            throw new BusinessException("系统提示词不能为空");
        }
        if (messages == null || messages.isEmpty()) {
            throw new BusinessException("消息不能为空");
        }
        List<Message> promptMessages = new ArrayList<>();
        promptMessages.add(new SystemMessage(systemPrompt));
        for (AiChatMessage message : messages) {
            promptMessages.add(toSpringAiMessage(message));
        }
        return promptMessages;
    }

    private Message toSpringAiMessage(AiChatMessage message) {
        String content = message.getContent() == null ? "" : message.getContent();
        String role = message.getRole() == null ? "user" : message.getRole().trim().toLowerCase();
        return switch (role) {
            case "assistant" -> new AssistantMessage(content);
            case "system" -> new SystemMessage(content);
            default -> new UserMessage(content);
        };
    }

    private String normalizeSingleLine(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.replace("\n", " ").trim();
    }
}
