package com.example.aistudyassistant.modules.goal.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("learning_goal")
public class LearningGoal {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;

    /** 目标科目 */
    private Long subjectId;
    /** 目标名称，如"期末高数 85 分" */
    private String title;
    /** 目标分数 */
    private Integer targetScore;
    /** 每日计划学习时长（分钟），供每日任务推送排程 */
    private Integer dailyMinutes;
    /** 目标开始日期 */
    private LocalDate startDate;
    /** 目标达成日/考试日 */
    private LocalDate targetDate;
    /** 当前预估分，由掌握度按 exam_weight 加权推算 */
    private BigDecimal estimatedScore;
    /** ACTIVE/ACHIEVED/EXPIRED/ABANDONED */
    private String status;

    /** 兼容保留：旧版周练习目标 */
    private Integer weeklyExerciseTarget;
    /** 兼容保留：旧版周时长目标 */
    private Integer weeklyStudyMinutesTarget;
    private String note;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
