package com.example.aistudyassistant.modules.dashboard.dto;

import lombok.Data;

import java.util.List;

@Data
public class TeacherDashboardResponse {
    private long myClassCount;
    private long totalStudents;
    private long todayExercises;
    private long todayQaCount;
    private long todayActiveStudents;
    private long totalWrongQuestionsInClass;
    private List<ClassSummaryItem> classSummary;

    @Data
    public static class ClassSummaryItem {
        private Long classId;
        private String className;
        private int memberCount;
        private long todayExercises;
        private long todayQaCount;
        private long totalWrongQuestions;
    }
}
