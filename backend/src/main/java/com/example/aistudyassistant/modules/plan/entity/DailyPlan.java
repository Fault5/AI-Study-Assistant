package com.example.aistudyassistant.modules.plan.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 某用户某天的学习计划。一个计划由多条 {@link DailyPlanItem} 组成，
 * 通过 item 的执行回写（actual_* 字段）驱动 completion_rate 变化。
 */
@Data
@TableName("daily_plan")
public class DailyPlan {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long goalId;
    private LocalDate planDate;
    private Integer plannedMinutes;
    private Integer actualMinutes;
    private BigDecimal completionRate;
    private String status;
    private String generatedBy;
    private Long agentTaskId;
    private String summary;
    private String adjustReason;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
