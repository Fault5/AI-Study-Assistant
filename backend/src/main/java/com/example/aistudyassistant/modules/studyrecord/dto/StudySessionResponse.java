package com.example.aistudyassistant.modules.studyrecord.dto;

import lombok.Data;

@Data
public class StudySessionResponse {
    private Long sessionId;
    private Integer durationMinutes;
    private String message;

    public StudySessionResponse() {
    }

    public StudySessionResponse(Long sessionId, Integer durationMinutes, String message) {
        this.sessionId = sessionId;
        this.durationMinutes = durationMinutes;
        this.message = message;
    }
}
