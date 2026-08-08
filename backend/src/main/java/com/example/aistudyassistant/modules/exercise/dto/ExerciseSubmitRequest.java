package com.example.aistudyassistant.modules.exercise.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ExerciseSubmitRequest {

    @NotNull(message = "学科不能为空")
    private Long subjectId;

    @NotBlank(message = "知识点不能为空")
    private String topic;

    @NotBlank(message = "题型不能为空")
    private String questionType;

    @NotBlank(message = "难度不能为空")
    private String difficulty;

    @NotNull(message = "题目数量不能为空")
    private Integer questionCount;

    @Valid
    @NotEmpty(message = "提交答案不能为空")
    private List<ExerciseAnswerItemRequest> answers;

    private Integer durationSeconds;

    /** 可选：本次提交对应的每日计划明细项 id（从今日任务点进练习时带上） */
    private Long planItemId;
}
