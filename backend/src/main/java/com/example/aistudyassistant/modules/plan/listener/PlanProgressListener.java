package com.example.aistudyassistant.modules.plan.listener;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.aistudyassistant.modules.plan.entity.DailyPlan;
import com.example.aistudyassistant.modules.plan.entity.DailyPlanItem;
import com.example.aistudyassistant.modules.plan.event.ExerciseSubmittedEvent;
import com.example.aistudyassistant.modules.plan.mapper.DailyPlanItemMapper;
import com.example.aistudyassistant.modules.plan.mapper.DailyPlanMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订阅 {@link ExerciseSubmittedEvent}，把真实作答回写到每日计划明细项，
 * 驱动 completion_rate 与 actual_* 字段——这是"计划 → 执行 → 回写"闭环的落点。
 */
@Component
public class PlanProgressListener {

    private static final Logger log = LoggerFactory.getLogger(PlanProgressListener.class);

    private final DailyPlanItemMapper dailyPlanItemMapper;
    private final DailyPlanMapper dailyPlanMapper;

    public PlanProgressListener(DailyPlanItemMapper dailyPlanItemMapper,
                                DailyPlanMapper dailyPlanMapper) {
        this.dailyPlanItemMapper = dailyPlanItemMapper;
        this.dailyPlanMapper = dailyPlanMapper;
    }

    @EventListener
    public void onExerciseSubmitted(ExerciseSubmittedEvent event) {
        if (event.planItemId() == null) {
            return;  // 自由练习，不关联计划
        }
        DailyPlanItem item = dailyPlanItemMapper.selectById(event.planItemId());
        if (item == null || !item.getUserId().equals(event.userId())) {
            log.warn("计划明细项不存在或不属于该用户，planItemId={} userId={}", event.planItemId(), event.userId());
            return;
        }

        dailyPlanItemMapper.update(null, new LambdaUpdateWrapper<DailyPlanItem>()
                .eq(DailyPlanItem::getId, item.getId())
                .set(DailyPlanItem::getBizId, event.paperId())
                .set(DailyPlanItem::getActualCount, event.totalCount())
                .set(DailyPlanItem::getActualCorrect, event.correctCount())
                .set(event.durationSeconds() != null,
                        DailyPlanItem::getActualMinutes, event.durationSeconds() / 60)
                .set(DailyPlanItem::getStatus, "DONE")
                .set(DailyPlanItem::getFinishedAt, LocalDateTime.now()));

        recomputePlanProgress(item.getPlanId(), item.getUserId());
    }

    /** 重算某计划的完成率与实际时长，全部完成则标记 COMPLETED */
    private void recomputePlanProgress(Long planId, Long userId) {
        DailyPlan plan = dailyPlanMapper.selectById(planId);
        if (plan == null) {
            return;
        }
        List<DailyPlanItem> items = dailyPlanItemMapper.selectList(new LambdaQueryWrapper<DailyPlanItem>()
                .eq(DailyPlanItem::getPlanId, planId));
        if (items.isEmpty()) {
            return;
        }
        long doneCount = items.stream().filter(i -> "DONE".equals(i.getStatus())).count();
        int actualMinutes = items.stream()
                .mapToInt(i -> i.getActualMinutes() == null ? 0 : i.getActualMinutes())
                .sum();
        BigDecimal rate = BigDecimal.valueOf(doneCount)
                .divide(BigDecimal.valueOf(items.size()), 3, RoundingMode.HALF_UP);

        String status = "PENDING";
        if (doneCount == items.size()) {
            status = "COMPLETED";
        } else if (doneCount > 0) {
            status = "IN_PROGRESS";
        }

        dailyPlanMapper.update(null, new LambdaUpdateWrapper<DailyPlan>()
                .eq(DailyPlan::getId, plan.getId())
                .set(DailyPlan::getCompletionRate, rate)
                .set(DailyPlan::getActualMinutes, actualMinutes)
                .set(DailyPlan::getStatus, status));
    }
}
