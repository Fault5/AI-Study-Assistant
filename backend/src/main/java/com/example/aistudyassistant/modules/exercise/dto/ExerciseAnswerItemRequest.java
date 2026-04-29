package com.example.aistudyassistant.modules.exercise.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ExerciseAnswerItemRequest {

    @NotNull(message = "题号不能为空")
    private Integer questionIndex;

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
