package com.example.aistudyassistant.modules.goal.dto;

import lombok.Data;

@Data
public class LearningGoalResponse {
    private Long id;
    private Integer weeklyExerciseTarget;
    private Integer weeklyStudyMinutesTarget;
    private Integer currentExerciseCount;
    private Integer currentStudyMinutes;
    private Integer exerciseProgressPercent;
    private Integer studyMinutesProgressPercent;
    private String note;
}
