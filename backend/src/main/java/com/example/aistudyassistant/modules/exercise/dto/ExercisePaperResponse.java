package com.example.aistudyassistant.modules.exercise.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExercisePaperResponse {
    private Long paperId;
    private String subjectName;
    private String topic;
    private String questionType;
    private String difficulty;
    private Integer questionCount;
    private Integer correctCount;
    private LocalDateTime createTime;
    private List<ExerciseRecordResponse> questions;
}
