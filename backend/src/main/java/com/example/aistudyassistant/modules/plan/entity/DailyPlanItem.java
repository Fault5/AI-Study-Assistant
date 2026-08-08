package com.example.aistudyassistant.modules.plan.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 每日计划的一条明细项（"复习 http 协议错题"、"练 5 道树的遍历"……）。
 *
 * <p>{@code bizId} + {@code actual_*} 是执行回写的落点：用户从今日任务点进练习并提交后，
 * 事件监听器按 planItemId 找到本记录，回填实际题量/正确数/耗时并置为 DONE，
 * 从而支撑 completion_rate 与"计划是否被执行"的判定。
 */
@Data
@TableName("daily_plan_item")
public class DailyPlanItem {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long planId;
    private Long userId;
    private Integer itemOrder;
    private String taskType;
    private Long subjectId;
    private Long knowledgePointId;
    private String title;
    private String description;
    private Integer targetCount;
    private Integer targetMinutes;
    private String difficulty;
    private String status;
    private Long bizId;
    private Integer actualCount;
    private Integer actualCorrect;
    private Integer actualMinutes;
    private BigDecimal masteryDelta;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
