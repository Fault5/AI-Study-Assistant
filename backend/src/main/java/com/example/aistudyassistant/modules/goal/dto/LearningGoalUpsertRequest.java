package com.example.aistudyassistant.modules.goal.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LearningGoalUpsertRequest {

    @Min(value = 1, message = "每周练习目标至少为1")
    @Max(value = 500, message = "每周练习目标不能超过500")
    private Integer weeklyExerciseTarget;

    @Min(value = 30, message = "每周学习时长目标至少30分钟")
    @Max(value = 20000, message = "每周学习时长目标不能超过20000分钟")
    private Integer weeklyStudyMinutesTarget;

    @Size(max = 255, message = "备注长度不能超过255")
    private String note;
}
