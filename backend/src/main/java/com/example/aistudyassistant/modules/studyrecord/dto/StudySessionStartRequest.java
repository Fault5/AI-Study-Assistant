package com.example.aistudyassistant.modules.studyrecord.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class StudySessionStartRequest {

    @NotBlank(message = "业务类型不能为空")
    private String bizType;

    private Long bizId;

    @NotBlank(message = "行为描述不能为空")
    private String actionDesc;
}
