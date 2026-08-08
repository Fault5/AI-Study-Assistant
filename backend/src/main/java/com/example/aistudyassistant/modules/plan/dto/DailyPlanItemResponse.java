package com.example.aistudyassistant.modules.plan.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class DailyPlanItemResponse {
    private Long id;
    private Integer itemOrder;
    private String taskType;
    private Long subjectId;
    private Long knowledgePointId;
    private String title;
    private String description;
    private Integer targetCount;
    private Integer targetMinutes;
    private String difficulty;
    private String status;
    private Long bizId;
    private Integer actualCount;
    private Integer actualCorrect;
    private Integer actualMinutes;
    private BigDecimal masteryDelta;
}
