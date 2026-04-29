package com.example.aistudyassistant.modules.studyrecord.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StudySessionEndRequest {

    @NotNull(message = "会话ID不能为空")
    private Long sessionId;
}
