package com.example.aistudyassistant.modules.exercise.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ExerciseGenerateRequest {

    @NotNull(message = "学科不能为空")
    private Long subjectId;

    @NotBlank(message = "知识点不能为空")
    private String topic;

    @NotBlank(message = "题型不能为空")
    private String questionType;

    private List<String> questionTypes;

    @NotBlank(message = "难度不能为空")
    private String difficulty;

    @NotNull(message = "题目数量不能为空")
    @Min(value = 1, message = "题目数量最少为1")
    @Max(value = 20, message = "题目数量最多为20")
    private Integer questionCount;

    private String mode = "FREE_PRACTICE";

    private Integer timeLimitSeconds;
}
