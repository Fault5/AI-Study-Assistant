package com.example.aistudyassistant.modules.goal.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class LearningGoalResponse {
    private Long id;
    private Long subjectId;
    private String title;
    private Integer targetScore;
    private Integer dailyMinutes;
    private LocalDate startDate;
    private LocalDate targetDate;
    private String status;
    /** 当前预估分（0~100），由掌握度按 exam_weight 加权推算 */
    private BigDecimal estimatedScore;
    /** targetScore − estimatedScore，为正表示尚有差距 */
    private Double gap;
    /** 距 targetDate 剩余天数 */
    private Long remainingDays;

    /** 兼容保留：旧周目标 */
    private Integer weeklyExerciseTarget;
    private Integer weeklyStudyMinutesTarget;
    private Integer currentExerciseCount;
    private Integer currentStudyMinutes;
    private Integer exerciseProgressPercent;
    private Integer studyMinutesProgressPercent;
    private String note;
}
