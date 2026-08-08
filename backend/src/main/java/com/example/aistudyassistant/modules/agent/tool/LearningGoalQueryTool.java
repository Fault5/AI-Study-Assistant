package com.example.aistudyassistant.modules.agent.tool;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.modules.goal.entity.LearningGoal;
import com.example.aistudyassistant.modules.goal.mapper.LearningGoalMapper;
import com.example.aistudyassistant.modules.goal.service.LearningGoalService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class LearningGoalQueryTool implements AgentToolBean {

    private final LearningGoalMapper learningGoalMapper;
    private final LearningGoalService learningGoalService;
    private final ObjectMapper objectMapper;

    public LearningGoalQueryTool(LearningGoalMapper learningGoalMapper,
                                 LearningGoalService learningGoalService,
                                 ObjectMapper objectMapper) {
        this.learningGoalMapper = learningGoalMapper;
        this.learningGoalService = learningGoalService;
        this.objectMapper = objectMapper;
    }

    @Tool(name = "query_learning_goals", description = "查询用户的学习目标，包括分数目标（目标分数、当前预估分、距目标差距、剩余天数）"
            + "与兼容保留的周练习/周时长目标。用于制定计划、评估目标达成可行性时参考。")
    public String queryLearningGoals(
            @ToolParam(description = "返回数量，默认5，最多20", required = false) Integer limit,
            ToolContext toolContext) {
        Long userId = AgentToolSupport.currentUserId(toolContext);
        int effectiveLimit = Math.max(1, Math.min(limit != null ? limit : 5, 20));

        LambdaQueryWrapper<LearningGoal> wrapper = new LambdaQueryWrapper<LearningGoal>()
                .eq(LearningGoal::getUserId, userId)
                .orderByDesc(LearningGoal::getCreateTime)
                .last("LIMIT " + effectiveLimit);

        List<LearningGoal> goals = learningGoalMapper.selectList(wrapper);
        List<Map<String, Object>> goalList = goals.stream()
                .map(g -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", g.getId());
                    item.put("subjectId", g.getSubjectId());
                    item.put("title", g.getTitle());
                    item.put("targetScore", g.getTargetScore());
                    item.put("dailyMinutes", g.getDailyMinutes());
                    item.put("targetDate", g.getTargetDate() != null ? g.getTargetDate().toString() : null);
                    item.put("estimatedScore", g.getEstimatedScore());
                    item.put("status", g.getStatus());
                    // 旧字段兼容
                    item.put("weeklyExerciseTarget", g.getWeeklyExerciseTarget());
                    item.put("weeklyStudyMinutesTarget", g.getWeeklyStudyMinutesTarget());
                    item.put("note", g.getNote());
                    item.put("createTime", g.getCreateTime() != null ? g.getCreateTime().toString() : null);
                    return item;
                })
                .toList();

        // 补当前预估分（若目标已设置但 estimated_score 未落库，实时算一次）
        if (effectiveLimit > 0) {
            try {
                var active = learningGoalService.getMyGoal(userId);
                if (active != null && active.getId() != null && active.getEstimatedScore() != null) {
                    goalList.forEach(g -> {
                        Object id = g.get("id");
                        if (id != null && active.getId().equals(Long.valueOf(id.toString()))) {
                            g.put("estimatedScore", active.getEstimatedScore());
                            g.put("gap", active.getGap());
                            g.put("remainingDays", active.getRemainingDays());
                        }
                    });
                }
            } catch (Exception e) {
                // 预估失败不影响查询
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalGoals", goals.size());
        result.put("goals", goalList);

        String resultJson = toJson(result);
        AgentToolSupport.recorder(toolContext).record("query_learning_goals",
                toJson(Map.of("limit", effectiveLimit)), resultJson);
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
