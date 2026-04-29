package com.example.aistudyassistant.modules.dashboard.dto;

import lombok.Data;

@Data
public class KnowledgeRadarItem {
    private String subjectName;
    private Double masterRate;
    private Integer totalQuestions;
    private Integer masteredQuestions;
}
