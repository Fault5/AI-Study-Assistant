package com.example.aistudyassistant.modules.dashboard.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class StudentDashboardResponse {
    private long todayQaCount;
    private long totalExerciseCount;
    private long unmasteredWrongCount;
    private long dueReviewCount;
    private List<DailyCount> weeklyStudyTrend;
    private List<SubjectCount> subjectExerciseDistribution;
    private Integer totalPoints;
    private Integer level;
    private String levelTitle;
    private Integer achievementCount;
    private Long unreadMessageCount;
    private List<DailyCount> weeklyExerciseTrend;
    private List<KnowledgeRadarItem> knowledgeRadar;
    private Integer streakDays;
    private Boolean checkedInToday;
    private Integer weeklyStudyMinutes;
    private List<ActionItem> actionItems;
    private List<String> monthlyCheckInDates;

    @Data
    @NoArgsConstructor
    public static class ActionItem {
        private String title;
        private String description;
        private String buttonText;
        private String path;
        private String tone;
        private String icon;
    }
}
