package com.example.aistudyassistant.modules.studyclass.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ClassChallengeCreateRequest {

    @NotBlank(message = "挑战标题不能为空")
    private String title;

    @NotBlank(message = "挑战描述不能为空")
    private String description;

    @NotNull(message = "截止日期不能为空")
    private String deadline;
}
