package com.example.aistudyassistant.modules.agent.tool;

import com.example.aistudyassistant.modules.goal.dto.LearningGoalUpsertRequest;
import com.example.aistudyassistant.modules.goal.service.LearningGoalService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

/**
 * 写工具：让 Agent 在对话里直接帮用户建立/更新"分数目标"。
 * 这是 Agent"有手"的关键一步——之前 13 个工具里 12 个只读，AI 只能建议不能落地。
 */
@Component
public class UpsertGoalTool implements AgentToolBean {

    private final LearningGoalService goalService;
    private final ObjectMapper objectMapper;
    private final com.example.aistudyassistant.modules.plan.service.PlanAdjustPolicy planAdjustPolicy;

    public UpsertGoalTool(LearningGoalService goalService,
                          ObjectMapper objectMapper,
                          com.example.aistudyassistant.modules.plan.service.PlanAdjustPolicy planAdjustPolicy) {
        this.goalService = goalService;
        this.objectMapper = objectMapper;
        this.planAdjustPolicy = planAdjustPolicy;
    }

    @Tool(name = "upsert_learning_goal", description = "为用户创建或更新学习目标（分数目标）。"
            + "当用户明确表达目标（如“我期末想考85分”“每天学1小时”）时调用；"
            + "返回目标 id、预估分（若已有练习数据）、距目标差距与剩余天数。")
    public String upsertGoal(
            @ToolParam(description = "目标科目 id，可通过 query_subjects 查询", required = false) Long subjectId,
            @ToolParam(description = "目标名称，如“期末高数85分”", required = false) String title,
            @ToolParam(description = "目标分数（0-100）", required = false) Integer targetScore,
            @ToolParam(description = "每日学习时长（分钟）", required = false) Integer dailyMinutes,
            @ToolParam(description = "目标达成日，格式 yyyy-MM-dd", required = false) String targetDate,
            ToolContext toolContext) {
        Long userId = AgentToolSupport.currentUserId(toolContext);

        LearningGoalUpsertRequest request = new LearningGoalUpsertRequest();
        request.setSubjectId(subjectId);
        request.setTitle(title);
        request.setTargetScore(targetScore);
        request.setDailyMinutes(dailyMinutes);
        if (targetDate != null) {
            try {
                request.setTargetDate(LocalDate.parse(targetDate));
            } catch (DateTimeParseException e) {
                return "{\"error\":\"目标日期格式不正确，请使用 yyyy-MM-dd 格式（如 2026-12-31）\"}";
            }
        }

        var response = goalService.upsertMyGoal(userId, request);

        Map<String, Object> result = new java.util.LinkedHashMap<>(Map.of(
                "goalId", response.getId(),
                "subjectId", response.getSubjectId(),
                "title", String.valueOf(response.getTitle()),
                "targetScore", String.valueOf(response.getTargetScore()),
                "dailyMinutes", String.valueOf(response.getDailyMinutes()),
                "estimatedScore", String.valueOf(response.getEstimatedScore()),
                "gap", String.valueOf(response.getGap()),
                "remainingDays", String.valueOf(response.getRemainingDays())));
        // 可行性预估：以自然语言告知"每天还需提升多少分"，直接可读
        String feasibility = planAdjustPolicy.estimateFeasibility(userId);
        if (feasibility != null) {
            result.put("feasibility", feasibility);
        }
        String resultJson = toJson(result);
        AgentToolSupport.recorder(toolContext).record("upsert_learning_goal",
                toJson(Map.of("subjectId", String.valueOf(subjectId), "title", String.valueOf(title),
                        "targetScore", String.valueOf(targetScore))), resultJson);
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
