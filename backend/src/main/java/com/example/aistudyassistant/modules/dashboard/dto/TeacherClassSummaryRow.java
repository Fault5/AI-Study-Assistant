package com.example.aistudyassistant.modules.dashboard.dto;

import lombok.Data;

@Data
public class TeacherClassSummaryRow {
    private Long classId;
    private String className;
    private Integer memberCount;
    private Long todayExercises;
    private Long todayQaCount;
    private Long totalWrongQuestions;
}
