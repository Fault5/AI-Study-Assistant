package com.example.aistudyassistant.modules.agent.tool;

import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionResponse;
import com.example.aistudyassistant.modules.wrongquestion.service.WrongQuestionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class ReviewScheduleTool implements AgentToolBean {

    private final WrongQuestionService wrongQuestionService;
    private final ObjectMapper objectMapper;

    public ReviewScheduleTool(WrongQuestionService wrongQuestionService, ObjectMapper objectMapper) {
        this.wrongQuestionService = wrongQuestionService;
        this.objectMapper = objectMapper;
    }

    @Tool(name = "get_due_reviews", description = "获取今天需要复习的错题列表（基于间隔重复算法到期）。用于提醒用户复习和安排复习计划。")
    public String getDueReviews(ToolContext toolContext) {
        Long userId = AgentToolSupport.currentUserId(toolContext);
        List<WrongQuestionResponse> dueList = wrongQuestionService.getDueToday(userId);

        List<Map<String, Object>> items = dueList.stream()
                .limit(20)
                .map(wq -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", wq.getId());
                    item.put("subjectName", wq.getSubjectName());
                    item.put("questionType", wq.getQuestionType());
                    item.put("stem", truncate(wq.getQuestionStem(), 100));
                    item.put("wrongCount", wq.getWrongCount());
                    item.put("reviewCount", wq.getReviewCount());
                    item.put("nextReviewDate", wq.getNextReviewDate() != null ? wq.getNextReviewDate().toString() : null);
                    return item;
                })
                .toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dueCount", dueList.size());
        result.put("dueReviews", items);

        String resultJson = toJson(result);
        AgentToolSupport.recorder(toolContext).record("get_due_reviews", "{}", resultJson);
        return resultJson;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{\"error\":\"序列化失败\"}";
        }
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return null;
        return text.length() <= maxLen ? text : text.substring(0, maxLen) + "...";
    }
}
