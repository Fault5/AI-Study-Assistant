package com.example.aistudyassistant.modules.plan.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class DailyPlanResponse {
    private Long id;
    private Long goalId;
    private LocalDate planDate;
    private Integer plannedMinutes;
    private Integer actualMinutes;
    private BigDecimal completionRate;
    private String status;
    private String summary;
    private String adjustReason;
    private List<DailyPlanItemResponse> items;
}
