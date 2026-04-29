package com.example.aistudyassistant.modules.exercise.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExerciseRecordResponse {
    private Long id;
    private Long subjectId;
    private String subjectName;
    private String topic;
    private String questionType;
    private String difficulty;
    private Integer questionIndex;
    private String questionStem;
    private List<ExerciseOptionResponse> options;
    private String correctAnswer;
    private String userAnswer;
    private Boolean correct;
    private String analysis;
    private Integer score;
    private String evaluationComment;
    private LocalDateTime createTime;
}
