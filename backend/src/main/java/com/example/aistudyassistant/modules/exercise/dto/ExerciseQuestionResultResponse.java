package com.example.aistudyassistant.modules.exercise.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExerciseQuestionResultResponse {
    private Long exerciseId;
    private Integer questionIndex;
    private String type;
    private String stem;
    private String userAnswer;
    private Boolean correct;
    private Integer score;
    private String correctAnswer;
    private String referenceAnswer;
    private String analysis;
    private String comment;
}
