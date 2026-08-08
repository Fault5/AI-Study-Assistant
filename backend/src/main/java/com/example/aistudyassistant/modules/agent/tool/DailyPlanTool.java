package com.example.aistudyassistant.modules.agent.tool;

import com.example.aistudyassistant.modules.plan.dto.DailyPlanItemResponse;
import com.example.aistudyassistant.modules.plan.dto.DailyPlanResponse;
import com.example.aistudyassistant.modules.plan.service.DailyPlanService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 写工具：让 Agent 主动为用户生成/查询"今日计划"。计划由规则引擎 {@code DailyPlanGenerator}
 * 决定学什么（到期复习、收益最高的待巩固知识点、待新学），Agent 只负责触发与解读结果。
 */
@Component
public class DailyPlanTool implements AgentToolBean {

    private final DailyPlanService planService;
    private final ObjectMapper objectMapper;

    public DailyPlanTool(DailyPlanService planService, ObjectMapper objectMapper) {
        this.planService = planService;
        this.objectMapper = objectMapper;
    }

    @Tool(name = "generate_daily_plan", description = "为用户生成今日学习计划（需要用户已设置分数目标）。"
            + "计划包含：到期错题复习、掌握度不足知识点的针对性练习、待学新知识点。"
            + "用户说“帮我安排今天的任务/今天练什么”时调用；返回计划明细项列表。")
    public String generateDailyPlan(
            @ToolParam(description = "计划日期，格式 yyyy-MM-dd，默认今天", required = false) String date,
            ToolContext toolContext) {
        Long userId = AgentToolSupport.currentUserId(toolContext);
        LocalDate planDate;
        try {
            planDate = date != null ? LocalDate.parse(date) : LocalDate.now();
        } catch (DateTimeParseException e) {
            return "{\"error\":\"日期格式不正确，请使用 yyyy-MM-dd 格式（如 2026-08-02）\"}";
        }

        DailyPlanResponse plan = planService.generate(userId, planDate);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("planId", plan.getId());
        result.put("planDate", String.valueOf(plan.getPlanDate()));
        result.put("plannedMinutes", plan.getPlannedMinutes());
        result.put("status", plan.getStatus());
        result.put("items", plan.getItems().stream().map(this::itemMap).toList());

        String resultJson = toJson(result);
        AgentToolSupport.recorder(toolContext).record("generate_daily_plan",
                toJson(Map.of("date", String.valueOf(planDate))), resultJson);
        return resultJson;
    }

    @Tool(name = "get_today_plan", description = "查询用户今日学习计划；当天尚未生成时自动生成。"
            + "返回计划明细项（复习/练习/新学）及其状态。")
    public String getTodayPlan(ToolContext toolContext) {
        Long userId = AgentToolSupport.currentUserId(toolContext);

        DailyPlanResponse plan = planService.getToday(userId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("planId", plan.getId());
        result.put("planDate", String.valueOf(plan.getPlanDate()));
        result.put("plannedMinutes", plan.getPlannedMinutes());
        result.put("actualMinutes", plan.getActualMinutes());
        result.put("completionRate", String.valueOf(plan.getCompletionRate()));
        result.put("status", plan.getStatus());
        result.put("summary", plan.getSummary());
        result.put("items", plan.getItems().stream().map(this::itemMap).toList());

        String resultJson = toJson(result);
        AgentToolSupport.recorder(toolContext).record("get_today_plan",
                toJson(Map.of("userId", String.valueOf(userId))), resultJson);
        return resultJson;
    }

    @Tool(name = "complete_plan_item", description = "标记今日计划中的某个明细项为已完成或跳过。"
            + "用户报告“练完了/这项我跳过”时调用；参数 itemId 来自 get_today_plan 或 generate_daily_plan 返回。")
    public String completePlanItem(
            @ToolParam(description = "计划明细项 id") Long itemId,
            @ToolParam(description = "目标状态：DONE 或 SKIPPED", required = false) String status,
            ToolContext toolContext) {
        Long userId = AgentToolSupport.currentUserId(toolContext);
        String effectiveStatus = status == null ? "DONE" : status;

        DailyPlanResponse plan = planService.updateItemStatus(userId, itemId, effectiveStatus);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("planId", plan.getId());
        result.put("status", plan.getStatus());
        result.put("completionRate", String.valueOf(plan.getCompletionRate()));
        result.put("updatedItemId", itemId);
        result.put("itemStatus", effectiveStatus);

        String resultJson = toJson(result);
        AgentToolSupport.recorder(toolContext).record("complete_plan_item",
                toJson(Map.of("itemId", String.valueOf(itemId), "status", effectiveStatus)), resultJson);
        return resultJson;
    }

    private Map<String, Object> itemMap(DailyPlanItemResponse item) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", item.getId());
        map.put("taskType", item.getTaskType());
        map.put("title", item.getTitle());
        map.put("description", item.getDescription());
        map.put("targetCount", item.getTargetCount());
        map.put("targetMinutes", item.getTargetMinutes());
        map.put("difficulty", item.getDifficulty());
        map.put("status", item.getStatus());
        map.put("knowledgePointId", item.getKnowledgePointId());
        return map;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{\"error\":\"序列化失败\"}";
        }
    }
}
