package com.example.aistudyassistant.modules.agent.tool;

import com.example.aistudyassistant.modules.summary.dto.SummaryResponse;
import com.example.aistudyassistant.modules.summary.service.SummaryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class SummaryGenerateTool implements AgentToolBean {

    private final SummaryService summaryService;
    private final ObjectMapper objectMapper;

    public SummaryGenerateTool(SummaryService summaryService, ObjectMapper objectMapper) {
        this.summaryService = summaryService;
        this.objectMapper = objectMapper;
    }

    @Tool(name = "generate_summary", description = "生成用户的学习总结，支持日/周/月总结。汇总问答、练习、文档学习记录，统计学科活跃度和答题正确率。")
    public String generateSummary(
            @ToolParam(description = "统计周期：DAY/WEEK/MONTH，默认WEEK", required = false) String periodType,
            ToolContext toolContext) {
        Long userId = AgentToolSupport.currentUserId(toolContext);
        String effectivePeriod = StringUtils.hasText(periodType) ? periodType : "WEEK";

        String resultJson;
        try {
            SummaryResponse summary = summaryService.generate(userId, effectivePeriod);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("periodType", summary.getPeriodType());
            result.put("startDate", summary.getStartDate());
            result.put("endDate", summary.getEndDate());
            result.put("summaryContent", summary.getSummaryContent());
            result.put("suggestions", summary.getSuggestions());
            result.put("subjectActivities", summary.getSubjectActivities());
            result.put("focusTopics", summary.getFocusTopics());
            result.put("exerciseSessionCount", summary.getExerciseSessionCount());
            result.put("exerciseTotalQuestions", summary.getExerciseTotalQuestions());
            result.put("exerciseCorrectCount", summary.getExerciseCorrectCount());

            resultJson = toJson(result);
        } catch (Exception e) {
            resultJson = "{\"error\":\"总结生成失败: " + escapeJson(e.getMessage()) + "\"}";
        }

        AgentToolSupport.recorder(toolContext).record("generate_summary",
                toJson(Map.of("periodType", effectivePeriod)), resultJson);
        return resultJson;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{\"error\":\"序列化失败\"}";
        }
    }

    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
