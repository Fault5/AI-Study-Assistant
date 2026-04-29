package com.example.aistudyassistant.modules.ai.service.impl;

import com.example.aistudyassistant.modules.ai.dto.AiChatMessage;
import com.example.aistudyassistant.modules.ai.entity.AiModelConfig;
import com.example.aistudyassistant.modules.ai.service.AiClientService;
import com.example.aistudyassistant.modules.ai.service.AiConfigService;
import com.example.aistudyassistant.modules.ai.service.AiGatewayClient;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.function.Consumer;

@Service
public class DatabaseDrivenAiClientService implements AiClientService {

    private static final String QA_SYSTEM_PROMPT = "你是一个面向大学生的AI学习助手，请基于用户问题给出准确、清晰、结构化的中文回答。";
    private static final String EXERCISE_JSON_SYSTEM_PROMPT = "你是一个结构化出题助手。你只能输出合法JSON，不能输出Markdown代码块，不能输出任何解释说明，不能省略字段。";
    private static final String ESSAY_EVALUATION_SYSTEM_PROMPT = "你是一个结构化判题助手。你只能输出合法JSON，不能输出Markdown代码块，不能输出任何额外解释。";
    private static final String WRONG_ANALYSIS_SYSTEM_PROMPT = "你是一个错题讲解助手，请围绕错误原因、正确思路和举一反三建议进行中文解析。";
    private static final String SUMMARY_SYSTEM_PROMPT = "你是一个学习总结助手，请根据学习记录输出中文总结、优势、问题和改进建议。";

    private final AiConfigService aiConfigService;
    private final AiGatewayClient aiGatewayClient;

    public DatabaseDrivenAiClientService(AiConfigService aiConfigService, AiGatewayClient aiGatewayClient) {
        this.aiConfigService = aiConfigService;
        this.aiGatewayClient = aiGatewayClient;
    }

    @Override
    public String chat(String question) {
        AiModelConfig config = aiConfigService.getEnabledConfig();
        return aiGatewayClient.chat(config, QA_SYSTEM_PROMPT, question);
    }

    @Override
    public String chatWithContext(String systemPrompt, List<AiChatMessage> messages) {
        AiModelConfig config = aiConfigService.getEnabledConfig();
        return aiGatewayClient.chat(config, systemPrompt, messages);
    }

    @Override
    public void streamChatWithContext(String systemPrompt, List<AiChatMessage> messages, Consumer<String> chunkConsumer) {
        AiModelConfig config = aiConfigService.getEnabledConfig();
        aiGatewayClient.streamChat(config, systemPrompt, messages, chunkConsumer);
    }

    @Override
    public String inferSubjectName(String content) {
        AiModelConfig config = aiConfigService.getEnabledConfig();
        String prompt = "请根据用户问题判断最可能的学科名称。只能输出一个简短学科名；如果无法判断，只输出UNKNOWN。\n问题：" + content;
        return normalizeSingleLine(aiGatewayClient.chat(config, "你是学科归类助手，只能输出一个学科名称或UNKNOWN。", prompt));
    }

    @Override
    public String inferKnowledgePoint(String subjectName, String content) {
        AiModelConfig config = aiConfigService.getEnabledConfig();
        String prompt = "已知学科：" + subjectName + "。\n请从用户问题中提取一个最核心的知识点名称。只能输出一个简短知识点名称；如果无法判断，只输出UNKNOWN。\n问题：" + content;
        return normalizeSingleLine(aiGatewayClient.chat(config, "你是知识点提取助手，只能输出一个知识点名称或UNKNOWN。", prompt));
    }

    @Override
    public String buildExercisePaper(String subjectName, String topic, String questionType, String difficulty, Integer count) {
        AiModelConfig config = aiConfigService.getEnabledConfig();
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
                + "学科=" + subjectName + "\n"
                + "知识点=" + topic + "\n"
                + "题型=" + questionType + "\n"
                + "难度=" + difficulty + "\n"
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
        return aiGatewayClient.chat(config, EXERCISE_JSON_SYSTEM_PROMPT, prompt);
    }

    @Override
    public String evaluateEssayAnswer(String subjectName,
                                      String topic,
                                      String difficulty,
                                      String stem,
                                      String referenceAnswer,
                                      String studentAnswer) {
        AiModelConfig config = aiConfigService.getEnabledConfig();
        String prompt = "请根据题目、参考答案和学生答案进行评分，只能输出JSON。\n"
                + "评分范围：0-100。\n"
                + "correct 表示是否达标，60分及以上返回 true，否则返回 false。\n"
                + "comment 用一句话概括评价，analysis 给出具体优缺点和改进建议。\n\n"
                + "题目：" + stem + "\n"
                + "学科：" + subjectName + "\n"
                + "知识点：" + topic + "\n"
                + "难度：" + difficulty + "\n"
                + "参考答案：" + referenceAnswer + "\n"
                + "学生答案：" + studentAnswer + "\n\n"
                + "输出格式：{\"score\":85,\"correct\":true,\"comment\":\"评价\",\"analysis\":\"详细评价\"}";
        return aiGatewayClient.chat(config, ESSAY_EVALUATION_SYSTEM_PROMPT, prompt);
    }

    @Override
    public String analyzeWrongQuestion(String stem, String userAnswer, String correctAnswer) {
        AiModelConfig config = aiConfigService.getEnabledConfig();
        String prompt = "题目：" + stem + "\n用户答案：" + userAnswer + "\n正确答案：" + correctAnswer + "\n请生成错题解析。";
        return aiGatewayClient.chat(config, WRONG_ANALYSIS_SYSTEM_PROMPT, prompt);
    }

    @Override
    public String summarize(String content) {
        AiModelConfig config = aiConfigService.getEnabledConfig();
        return aiGatewayClient.chat(config, SUMMARY_SYSTEM_PROMPT, content);
    }

    private String normalizeSingleLine(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.replace("\n", " ").trim();
    }
}
