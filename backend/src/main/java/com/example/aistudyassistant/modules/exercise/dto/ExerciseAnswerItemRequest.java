package com.example.aistudyassistant.modules.exercise.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ExerciseAnswerItemRequest {

    @NotNull(message = "题号不能为空")
    private Integer questionIndex;

    /** 题库中的题目 id（来自 generate 响应）；自由练习路径可以为 null */
    private Long questionId;

    /** 该题作答耗时（秒），用于 SM-2 质量评分与难度校准；可选 */
    private Integer elapsedSeconds;

    @NotBlank(message = "题型不能为空")
    private String type;

    @NotBlank(message = "题干不能为空")
    private String stem;

    private List<ExerciseOptionResponse> options;

    private String correctAnswer;

    private String analysis;

    private String referenceAnswer;

    @NotBlank(message = "作答不能为空")
    private String userAnswer;
}
