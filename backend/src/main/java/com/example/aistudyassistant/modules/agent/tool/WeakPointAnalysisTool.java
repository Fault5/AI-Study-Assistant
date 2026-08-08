package com.example.aistudyassistant.modules.agent.tool;

import com.example.aistudyassistant.modules.wrongquestion.dto.WeakPointAnalysisResponse;
import com.example.aistudyassistant.modules.wrongquestion.service.WrongQuestionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class WeakPointAnalysisTool implements AgentToolBean {

    private final WrongQuestionService wrongQuestionService;
    private final ObjectMapper objectMapper;

    public WeakPointAnalysisTool(WrongQuestionService wrongQuestionService, ObjectMapper objectMapper) {
        this.wrongQuestionService = wrongQuestionService;
        this.objectMapper = objectMapper;
    }

    @Tool(name = "analyze_weak_points", description = "分析用户的学习薄弱点，包括错题的学科分布、题型分布，以及AI给出的学习建议。用于制定针对性学习计划。")
    public String analyzeWeakPoints(ToolContext toolContext) {
        Long userId = AgentToolSupport.currentUserId(toolContext);
        WeakPointAnalysisResponse analysis = wrongQuestionService.analyzeWeakPoints(userId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("subjectDistribution", analysis.getSubjectDistribution());
        result.put("typeDistribution", analysis.getTypeDistribution());
        result.put("aiAdvice", analysis.getAiAdvice());

        String resultJson = toJson(result);
        AgentToolSupport.recorder(toolContext).record("analyze_weak_points", "{}", resultJson);
        return resultJson;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{\"error\":\"序列化失败\"}";
        }
    }
}
