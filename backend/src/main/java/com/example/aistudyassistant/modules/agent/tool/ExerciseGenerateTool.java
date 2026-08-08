package com.example.aistudyassistant.modules.agent.tool;

import com.example.aistudyassistant.modules.exercise.dto.ExerciseGenerateRequest;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseGenerateResponse;
import com.example.aistudyassistant.modules.exercise.service.ExerciseService;
import com.example.aistudyassistant.modules.mastery.dto.TopicMastery;
import com.example.aistudyassistant.modules.mastery.service.KnowledgeMasteryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class ExerciseGenerateTool implements AgentToolBean {

    private final ExerciseService exerciseService;
    private final KnowledgeMasteryService masteryService;
    private final ObjectMapper objectMapper;

    public ExerciseGenerateTool(ExerciseService exerciseService, KnowledgeMasteryService masteryService, ObjectMapper objectMapper) {
        this.exerciseService = exerciseService;
        this.masteryService = masteryService;
        this.objectMapper = objectMapper;
    }

    @Tool(name = "generate_exercise", description = "为用户生成练习题。可以指定学科、知识点、题型和难度；不指定知识点或难度时，"
            + "会根据用户过往练习的掌握度数据自动选择薄弱知识点、匹配合适难度（自适应出题），而不是固定给中等难度的综合练习。"
            + "当用户需要练习或Agent判断需要针对性训练时调用。")
    public String generateExercise(
            @ToolParam(description = "学科ID，必填。不确定时先调用 query_subjects 查询") Long subjectId,
            @ToolParam(description = "知识点主题，不传则根据掌握度数据自动选择薄弱知识点（无数据时为综合练习）", required = false) String topic,
            @ToolParam(description = "题型：选择题/填空题/判断题/简答题/混合，不传默认选择题", required = false) String questionType,
            @ToolParam(description = "难度：简单/中等/困难，不传则根据所选知识点的掌握度自动匹配（无数据时为中等）", required = false) String difficulty,
            @ToolParam(description = "题目数量，默认5，最多20", required = false) Integer questionCount,
            ToolContext toolContext) {
        Long userId = AgentToolSupport.currentUserId(toolContext);

        TopicMastery adaptiveTarget = !StringUtils.hasText(topic) && subjectId != null
                ? masteryService.findWeakestConfidentTopic(userId, subjectId)
                : null;

        String effectiveTopic = resolveTopic(topic, adaptiveTarget);
        String effectiveType = StringUtils.hasText(questionType) ? questionType : "选择题";
        String effectiveDifficulty = resolveDifficulty(difficulty, adaptiveTarget);
        int effectiveCount = questionCount != null ? Math.max(1, Math.min(questionCount, 20)) : 5;

        String resultJson;
        if (subjectId == null) {
            resultJson = "{\"error\":\"学科ID不能为空\"}";
        } else {
            ExerciseGenerateRequest request = new ExerciseGenerateRequest();
            request.setSubjectId(subjectId);
            request.setTopic(effectiveTopic);
            request.setQuestionType(effectiveType);
            request.setDifficulty(effectiveDifficulty);
            request.setQuestionCount(effectiveCount);
            request.setMode("FREE_PRACTICE");

            try {
                ExerciseGenerateResponse response = exerciseService.generate(userId, request);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("subjectName", response.getSubjectName());
                result.put("topic", response.getTopic());
                result.put("questionType", response.getQuestionType());
                result.put("difficulty", response.getDifficulty());
                result.put("questionCount", response.getQuestions() != null ? response.getQuestions().size() : 0);
                result.put("questions", response.getQuestions());

                resultJson = toJson(result);
            } catch (Exception e) {
                resultJson = "{\"error\":\"练习生成失败: " + escapeJson(e.getMessage()) + "\"}";
            }
        }

        AgentToolSupport.recorder(toolContext).record("generate_exercise",
                toJson(Map.of("subjectId", String.valueOf(subjectId), "topic", effectiveTopic,
                        "questionType", effectiveType, "difficulty", effectiveDifficulty, "questionCount", effectiveCount)),
                resultJson);
        return resultJson;
    }

    /** 模型明确指定的知识点优先；否则用掌握度数据里最薄弱（且样本量足够）的知识点；都没有则退回综合练习。 */
    private String resolveTopic(String topic, TopicMastery adaptiveTarget) {
        if (StringUtils.hasText(topic)) {
            return topic;
        }
        if (adaptiveTarget != null) {
            return adaptiveTarget.getTopic();
        }
        return "综合练习";
    }

    /** 模型明确指定的难度优先；否则按自适应目标知识点的掌握度分数推荐难度；都没有则退回中等。 */
    private String resolveDifficulty(String difficulty, TopicMastery adaptiveTarget) {
        if (StringUtils.hasText(difficulty)) {
            return difficulty;
        }
        if (adaptiveTarget != null) {
            String suggested = masteryService.suggestDifficulty(adaptiveTarget.getMasteryScore());
            if (StringUtils.hasText(suggested)) {
                return suggested;
            }
        }
        return "中等";
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{\"error\":\"序列化失败\"}";
        }
    }

    private String escapeJson(String text) {
        if (!StringUtils.hasText(text)) return "";
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
