package com.example.aistudyassistant.modules.plan.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.aistudyassistant.modules.goal.entity.LearningGoal;
import com.example.aistudyassistant.modules.goal.mapper.LearningGoalMapper;
import com.example.aistudyassistant.modules.plan.entity.DailyPlan;
import com.example.aistudyassistant.modules.plan.mapper.DailyPlanMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 计划动态调整策略——"全程 AI 主导"的纠偏机制，规则明确、可解释：
 *
 * <ul>
 *   <li>连续 3 天完成率低于 50%：自动下调 daily_minutes（每天任务太多，减载）；</li>
 *   <li>连续 3 天完成率高于 95%：自动上调 daily_minutes 或提高难度（吃不饱，加量）；</li>
 *   <li>到期复习积压超过阈值：提示优先清复习（由生成引擎的复习占比上限自然约束）。</li>
 * </ul>
 *
 * <p>每次调整都把原因写进 {@code daily_plan.adjust_reason}，用户可以看见"为什么今天的计划变了"——
 * 不可解释的智能在教育产品里等于不可信。
 */
@Service
public class PlanAdjustPolicy {

    private static final Logger log = LoggerFactory.getLogger(PlanAdjustPolicy.class);
    private static final int RECENT_DAYS = 3;
    private static final double LOW_RATE = 0.5;
    private static final double HIGH_RATE = 0.95;
    private static final double ADJUST_RATIO = 0.2;
    private static final int MIN_DAILY_MINUTES = 15;
    private static final int MAX_DAILY_MINUTES = 240;

    private final DailyPlanMapper dailyPlanMapper;
    private final LearningGoalMapper learningGoalMapper;

    public PlanAdjustPolicy(DailyPlanMapper dailyPlanMapper, LearningGoalMapper learningGoalMapper) {
        this.dailyPlanMapper = dailyPlanMapper;
        this.learningGoalMapper = learningGoalMapper;
    }

    /**
     * 基于最近 {@value #RECENT_DAYS} 天完成率，调整用户的每日时长目标。
     * 返回本次调整说明（无调整返回 null），由调用方决定是否展示/落库。
     */
    public String adjustDailyBudget(Long userId) {
        List<DailyPlan> recent = dailyPlanMapper.selectList(new LambdaQueryWrapper<DailyPlan>()
                .eq(DailyPlan::getUserId, userId)
                .ge(DailyPlan::getPlanDate, LocalDate.now().minusDays(RECENT_DAYS))
                .le(DailyPlan::getPlanDate, LocalDate.now().minusDays(1))
                .orderByDesc(DailyPlan::getPlanDate)
                .last("LIMIT " + RECENT_DAYS));
        if (recent.size() < RECENT_DAYS) {
            return null;  // 数据不足，不动
        }

        double avgRate = recent.stream()
                .mapToDouble(p -> p.getCompletionRate() == null ? 0 : p.getCompletionRate().doubleValue())
                .average().orElse(0);

        List<LearningGoal> activeGoals = learningGoalMapper.selectList(new LambdaQueryWrapper<LearningGoal>()
                .eq(LearningGoal::getUserId, userId)
                .eq(LearningGoal::getStatus, "ACTIVE"));
        if (activeGoals.isEmpty()) {
            return null;
        }

        String reason = null;
        if (avgRate < LOW_RATE) {
            // 连续完成率低：减载
            for (LearningGoal goal : activeGoals) {
                int current = goal.getDailyMinutes() == null ? 60 : goal.getDailyMinutes();
                int reduced = Math.max(MIN_DAILY_MINUTES, (int) (current * (1 - ADJUST_RATIO)));
                if (reduced != current) {
                    learningGoalMapper.update(null, new LambdaUpdateWrapper<LearningGoal>()
                            .eq(LearningGoal::getId, goal.getId())
                            .set(LearningGoal::getDailyMinutes, reduced));
                }
            }
            int shownMin = activeGoals.get(0).getDailyMinutes() == null ? 60 : activeGoals.get(0).getDailyMinutes();
            reason = String.format("最近 %d 天计划完成率均值 %.0f%%，已自动将每日任务时长下调 20%%（当前日均 %d 分钟）。",
                    RECENT_DAYS, avgRate * 100, shownMin);
            log.info("用户 {} 计划完成率低，已下调每日时长: {}", userId, reason);
        } else if (avgRate > HIGH_RATE) {
            // 连续完成率很好：加量
            for (LearningGoal goal : activeGoals) {
                int current = goal.getDailyMinutes() == null ? 60 : goal.getDailyMinutes();
                int increased = Math.min(MAX_DAILY_MINUTES, (int) (current * (1 + ADJUST_RATIO)));
                if (increased != current) {
                    learningGoalMapper.update(null, new LambdaUpdateWrapper<LearningGoal>()
                            .eq(LearningGoal::getId, goal.getId())
                            .set(LearningGoal::getDailyMinutes, increased));
                }
            }
            int shownMin = activeGoals.get(0).getDailyMinutes() == null ? 60 : activeGoals.get(0).getDailyMinutes();
            reason = String.format("最近 %d 天计划完成率均值 %.0f%%，表现很好，已自动将每日任务时长上调 20%%（当前日均 %d 分钟）。",
                    RECENT_DAYS, avgRate * 100, shownMin);
            log.info("用户 {} 计划完成率高，已上调每日时长: {}", userId, reason);
        }
        return reason;
    }

    /**
     * 目标可行性预估：按当前剩余天数与差距，估算每天需要提升多少分才能达成。
     * 返回描述文本；无目标或无法预估时返回 null。
     */
    public String estimateFeasibility(Long userId) {
        LearningGoal goal = learningGoalMapper.selectOne(new LambdaQueryWrapper<LearningGoal>()
                .eq(LearningGoal::getUserId, userId)
                .eq(LearningGoal::getStatus, "ACTIVE")
                .isNotNull(LearningGoal::getTargetScore)
                .orderByAsc(LearningGoal::getTargetDate)
                .last("LIMIT 1"));
        if (goal == null || goal.getTargetScore() == null || goal.getEstimatedScore() == null) {
            return null;
        }
        long remainingDays = Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), goal.getTargetDate()));
        double gap = goal.getTargetScore() - goal.getEstimatedScore().doubleValue();
        if (gap <= 0) {
            return String.format("目标「%s」当前预估分 %.1f 已达成目标 %d 分，可以冲击更高目标。",
                    goal.getTitle(), goal.getEstimatedScore(), goal.getTargetScore());
        }
        if (remainingDays == 0) {
            return String.format("目标「%s」今天到期，还差 %.1f 分未达成。", goal.getTitle(), gap);
        }
        double neededPerDay = gap / remainingDays;
        return String.format("目标「%s」距截止还有 %d 天，差 %.1f 分。按当前进度，每天约需提升 %.1f 分才能达成；"
                + "建议优先练习 exam_weight 高的薄弱知识点。", goal.getTitle(), remainingDays, gap, neededPerDay);
    }
}
