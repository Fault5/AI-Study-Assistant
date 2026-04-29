package com.example.aistudyassistant.modules.studyclass.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ClassChallengeSubmitRequest {

    @NotNull(message = "得分不能为空")
    @Min(value = 0, message = "得分最少为0")
    @Max(value = 100, message = "得分最多为100")
    private Integer score;

    private String comment;
}
