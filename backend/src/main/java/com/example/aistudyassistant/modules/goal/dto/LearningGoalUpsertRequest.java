package com.example.aistudyassistant.modules.goal.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class LearningGoalUpsertRequest {

    /** 分数目标：目标科目 */
    private Long subjectId;

    /** 分数目标：目标名称 */
    @Size(max = 100, message = "目标名称长度不能超过100")
    private String title;

    /** 分数目标：目标分数 */
    @Min(value = 1, message = "目标分数至少为1")
    @Max(value = 100, message = "目标分数不能超过100")
    private Integer targetScore;

    /** 分数目标：每日学习时长（分钟） */
    @Min(value = 10, message = "每日学习时长至少10分钟")
    @Max(value = 1440, message = "每日学习时长不能超过1440分钟")
    private Integer dailyMinutes;

    /** 分数目标：开始日期 */
    private LocalDate startDate;

    /** 分数目标：目标达成日/考试日 */
    private LocalDate targetDate;

    @Min(value = 1, message = "每周练习目标至少为1")
    @Max(value = 500, message = "每周练习目标不能超过500")
    private Integer weeklyExerciseTarget;

    @Min(value = 30, message = "每周学习时长目标至少30分钟")
    @Max(value = 20000, message = "每周学习时长目标不能超过20000分钟")
    private Integer weeklyStudyMinutesTarget;

    @Size(max = 255, message = "备注长度不能超过255")
    private String note;
}
