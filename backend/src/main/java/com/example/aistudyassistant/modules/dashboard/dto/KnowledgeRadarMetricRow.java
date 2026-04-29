package com.example.aistudyassistant.modules.dashboard.dto;

import lombok.Data;

@Data
public class KnowledgeRadarMetricRow {
    private String subjectName;
    private Long totalCount;
    private Long masteredCount;
}
