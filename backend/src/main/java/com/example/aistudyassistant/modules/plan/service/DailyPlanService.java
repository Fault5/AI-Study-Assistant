package com.example.aistudyassistant.modules.plan.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.plan.dto.DailyPlanItemResponse;
import com.example.aistudyassistant.modules.plan.dto.DailyPlanResponse;
import com.example.aistudyassistant.modules.plan.entity.DailyPlan;
import com.example.aistudyassistant.modules.plan.entity.DailyPlanItem;
import com.example.aistudyassistant.modules.plan.mapper.DailyPlanItemMapper;
import com.example.aistudyassistant.modules.plan.mapper.DailyPlanMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * 每日计划读取与状态流转：今日计划（无则自动生成）、历史、明细项完成/跳过。
 */
@Service
public class DailyPlanService {

    private final DailyPlanGenerator generator;
    private final DailyPlanMapper dailyPlanMapper;
    private final DailyPlanItemMapper dailyPlanItemMapper;

    public DailyPlanService(DailyPlanGenerator generator,
                            DailyPlanMapper dailyPlanMapper,
                            DailyPlanItemMapper dailyPlanItemMapper) {
        this.generator = generator;
        this.dailyPlanMapper = dailyPlanMapper;
        this.dailyPlanItemMapper = dailyPlanItemMapper;
    }

    /** 今日计划；当天未生成则自动生成（幂等）。 */
    public DailyPlanResponse getToday(Long userId) {
        LocalDate today = LocalDate.now();
        DailyPlan plan = dailyPlanMapper.selectOne(new LambdaQueryWrapper<DailyPlan>()
                .eq(DailyPlan::getUserId, userId)
                .eq(DailyPlan::getPlanDate, today)
                .last("LIMIT 1"));
        if (plan != null) {
            List<DailyPlanItem> items = listItems(plan.getId());
            if (!items.isEmpty()) {
                return toResponse(plan, items);
            }
            // 当天生成过但没有任何任务项：很可能当时科目还没有知识点。
            // 删掉后重走生成流程（generate 内部会尝试 AI 自动补齐知识点）。
            dailyPlanItemMapper.delete(new LambdaQueryWrapper<DailyPlanItem>()
                    .eq(DailyPlanItem::getPlanId, plan.getId()));
            dailyPlanMapper.deleteById(plan.getId());
        }
        // 无目标时生成会抛 BusinessException，这里放行由上层决定是否展示引导
        return generateIdempotent(userId, today);
    }

    /** 手动触发生成某天计划（当天已有则返回已有） */
    public DailyPlanResponse generate(Long userId, LocalDate date) {
        return generateIdempotent(userId, date == null ? LocalDate.now() : date);
    }

    /**
     * 并发兜底：两个请求同时触发生成时，唯一索引 uk_daily_plan_user_date 会拦下后到者
     * （抛 DuplicateKeyException），此时重查并返回先到者生成的计划，而不是报 500。
     */
    private DailyPlanResponse generateIdempotent(Long userId, LocalDate date) {
        try {
            return generator.generate(userId, date);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            DailyPlan plan = dailyPlanMapper.selectOne(new LambdaQueryWrapper<DailyPlan>()
                    .eq(DailyPlan::getUserId, userId)
                    .eq(DailyPlan::getPlanDate, date)
                    .last("LIMIT 1"));
            if (plan != null) {
                List<DailyPlanItem> items = listItems(plan.getId());
                if (!items.isEmpty()) {
                    return toResponse(plan, items);
                }
                // 后到者的计划可能只有 plan 头没有明细（先到者还未插完明细），等待片刻重查
                try {
                    Thread.sleep(100);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                plan = dailyPlanMapper.selectOne(new LambdaQueryWrapper<DailyPlan>()
                        .eq(DailyPlan::getUserId, userId)
                        .eq(DailyPlan::getPlanDate, date)
                        .last("LIMIT 1"));
                if (plan != null) {
                    return toResponse(plan, listItems(plan.getId()));
                }
            }
            throw e;
        }
    }

    public List<DailyPlanResponse> listHistory(Long userId, LocalDate from, LocalDate to) {
        return dailyPlanMapper.selectList(new LambdaQueryWrapper<DailyPlan>()
                        .eq(DailyPlan::getUserId, userId)
                        .ge(from != null, DailyPlan::getPlanDate, from)
                        .le(to != null, DailyPlan::getPlanDate, to)
                        .orderByDesc(DailyPlan::getPlanDate))
                .stream()
                .map(plan -> toResponse(plan, listItems(plan.getId())))
                .toList();
    }

    /** 用户手动勾选完成 / 跳过某明细项 */
    public DailyPlanResponse updateItemStatus(Long userId, Long itemId, String status) {
        if (!List.of("DONE", "SKIPPED", "PENDING").contains(status)) {
            throw new BusinessException(400, "非法状态: " + status);
        }
        DailyPlanItem item = dailyPlanItemMapper.selectById(itemId);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new BusinessException(404, "计划明细项不存在");
        }
        dailyPlanItemMapper.update(null, new LambdaUpdateWrapper<DailyPlanItem>()
                .eq(DailyPlanItem::getId, itemId)
                .set(DailyPlanItem::getStatus, status)
                .set("DONE".equals(status), DailyPlanItem::getFinishedAt, java.time.LocalDateTime.now()));
        recomputePlanProgress(item.getPlanId());
        DailyPlan plan = dailyPlanMapper.selectById(item.getPlanId());
        return toResponse(plan, listItems(plan.getId()));
    }

    private void recomputePlanProgress(Long planId) {
        List<DailyPlanItem> items = listItems(planId);
        if (items.isEmpty()) {
            return;
        }
        long done = items.stream().filter(i -> "DONE".equals(i.getStatus())).count();
        java.math.BigDecimal rate = java.math.BigDecimal.valueOf(done)
                .divide(java.math.BigDecimal.valueOf(items.size()), 3, java.math.RoundingMode.HALF_UP);
        String status = done == items.size() ? "COMPLETED" : (done > 0 ? "IN_PROGRESS" : "PENDING");
        dailyPlanMapper.update(null, new LambdaUpdateWrapper<DailyPlan>()
                .eq(DailyPlan::getId, planId)
                .set(DailyPlan::getCompletionRate, rate)
                .set(DailyPlan::getStatus, status));
    }

    private List<DailyPlanItem> listItems(Long planId) {
        return dailyPlanItemMapper.selectList(new LambdaQueryWrapper<DailyPlanItem>()
                .eq(DailyPlanItem::getPlanId, planId)
                .orderByAsc(DailyPlanItem::getItemOrder));
    }

    private DailyPlanResponse toResponse(DailyPlan plan, List<DailyPlanItem> items) {
        DailyPlanResponse response = new DailyPlanResponse();
        response.setId(plan.getId());
        response.setGoalId(plan.getGoalId());
        response.setPlanDate(plan.getPlanDate());
        response.setPlannedMinutes(plan.getPlannedMinutes());
        response.setActualMinutes(plan.getActualMinutes());
        response.setCompletionRate(plan.getCompletionRate());
        response.setStatus(plan.getStatus());
        response.setSummary(plan.getSummary());
        response.setAdjustReason(plan.getAdjustReason());
        response.setItems(items.stream().map(this::toItemResponse).toList());
        return response;
    }

    private DailyPlanItemResponse toItemResponse(DailyPlanItem item) {
        DailyPlanItemResponse response = new DailyPlanItemResponse();
        response.setId(item.getId());
        response.setItemOrder(item.getItemOrder());
        response.setTaskType(item.getTaskType());
        response.setSubjectId(item.getSubjectId());
        response.setKnowledgePointId(item.getKnowledgePointId());
        response.setTitle(item.getTitle());
        response.setDescription(item.getDescription());
        response.setTargetCount(item.getTargetCount());
        response.setTargetMinutes(item.getTargetMinutes());
        response.setDifficulty(item.getDifficulty());
        response.setStatus(item.getStatus());
        response.setBizId(item.getBizId());
        response.setActualCount(item.getActualCount());
        response.setActualCorrect(item.getActualCorrect());
        response.setActualMinutes(item.getActualMinutes());
        response.setMasteryDelta(item.getMasteryDelta());
        return response;
    }
}
