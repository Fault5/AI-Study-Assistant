package com.example.aistudyassistant.modules.dashboard.dto;

import lombok.Data;

@Data
public class AdminDashboardResponse {
    private long totalUsers;
    private long studentCount;
    private long teacherCount;
    private long adminCount;
    private long enabledModels;
    private long todayQaCount;
    private long todayExerciseCount;
    private long todayDocumentCount;
    private long todaySummaryCount;
    private long totalQaCount;
    private long totalExerciseCount;
    private long totalDocumentCount;
    private long totalSummaryCount;
    private long activeUsersToday;
    private long totalWrongQuestions;
    private long totalClasses;
    private long totalClassMembers;
    private long todayMessages;
    private long totalMessages;
    private long totalAchievements;
}
