package com.example.aistudyassistant.modules.agent.tool;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.modules.agent.service.AgentStepRecorder;
import com.example.aistudyassistant.modules.wrongquestion.entity.WrongQuestion;
import com.example.aistudyassistant.modules.wrongquestion.mapper.WrongQuestionMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class WrongQuestionQueryTool implements AgentToolBean {

    private final WrongQuestionMapper wrongQuestionMapper;
    private final ObjectMapper objectMapper;

    public WrongQuestionQueryTool(WrongQuestionMapper wrongQuestionMapper, ObjectMapper objectMapper) {
        this.wrongQuestionMapper = wrongQuestionMapper;
        this.objectMapper = objectMapper;
    }

    @Tool(name = "query_wrong_questions", description = "查询用户的错题本，了解错题分布、错误次数、掌握状态。用于分析学习薄弱点和制定复习计划。")
    public String queryWrongQuestions(
            @ToolParam(description = "按学科ID筛选，不传则不筛选", required = false) Long subjectId,
            @ToolParam(description = "0=未掌握，1=已掌握，不传=全部", required = false) Integer mastered,
            @ToolParam(description = "返回数量，默认20，最多100", required = false) Integer limit,
            ToolContext toolContext) {
        Long userId = AgentToolSupport.currentUserId(toolContext);
        int effectiveLimit = clampLimit(limit != null ? limit : 20);

        LambdaQueryWrapper<WrongQuestion> wrapper = new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(subjectId != null, WrongQuestion::getSubjectId, subjectId)
                .eq(mastered != null, WrongQuestion::getMastered, mastered)
                .orderByDesc(WrongQuestion::getWrongCount)
                .orderByDesc(WrongQuestion::getCreateTime)
                .last("LIMIT " + effectiveLimit);

        List<WrongQuestion> wrongQuestions = wrongQuestionMapper.selectList(wrapper);

        Map<String, Long> subjectDist = wrongQuestions.stream()
                .filter(wq -> wq.getMastered() != null && wq.getMastered() == 0)
                .collect(Collectors.groupingBy(
                        wq -> wq.getSubjectName() != null ? wq.getSubjectName() : "未知学科",
                        Collectors.counting()));

        Map<String, Long> typeDist = wrongQuestions.stream()
                .filter(wq -> wq.getMastered() != null && wq.getMastered() == 0)
                .collect(Collectors.groupingBy(
                        wq -> StringUtils.hasText(wq.getQuestionType()) ? wq.getQuestionType() : "未知题型",
                        Collectors.counting()));

        long unmasteredCount = wrongQuestions.stream().filter(wq -> wq.getMastered() != null && wq.getMastered() == 0).count();
        long dueTodayCount = wrongQuestions.stream()
                .filter(wq -> wq.getMastered() != null && wq.getMastered() == 0)
                .filter(wq -> wq.getNextReviewDate() != null && !wq.getNextReviewDate().isAfter(LocalDate.now()))
                .count();

        List<Map<String, Object>> frequentWrong = wrongQuestions.stream()
                .filter(wq -> wq.getWrongCount() != null && wq.getWrongCount() >= 2 && wq.getMastered() != null && wq.getMastered() == 0)
                .limit(5)
                .map(wq -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", wq.getId());
                    item.put("subjectName", wq.getSubjectName());
                    item.put("questionType", wq.getQuestionType());
                    item.put("stem", truncate(wq.getQuestionStem(), 100));
                    item.put("wrongCount", wq.getWrongCount());
                    item.put("nextReviewDate", wq.getNextReviewDate() != null ? wq.getNextReviewDate().toString() : null);
                    return item;
                })
                .toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalQueried", wrongQuestions.size());
        result.put("unmasteredCount", unmasteredCount);
        result.put("dueTodayCount", dueTodayCount);
        result.put("subjectDistribution", subjectDist);
        result.put("typeDistribution", typeDist);
        result.put("frequentWrongQuestions", frequentWrong);

        String resultJson = toJson(result);
        AgentToolSupport.recorder(toolContext).record("query_wrong_questions",
                toJson(Map.of("subjectId", String.valueOf(subjectId), "mastered", String.valueOf(mastered), "limit", effectiveLimit)),
                resultJson);
        return resultJson;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{\"error\":\"序列化失败\"}";
        }
    }

    private int clampLimit(int limit) {
        return Math.max(1, Math.min(limit, 100));
    }

    private String truncate(String text, int maxLen) {
        if (!StringUtils.hasText(text)) return null;
        return text.length() <= maxLen ? text : text.substring(0, maxLen) + "...";
    }
}
