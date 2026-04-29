package com.example.aistudyassistant.modules.exercise.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ExerciseEssayEvaluationResult {
    private Integer score;
    private Boolean correct;
    private String comment;
    private String analysis;
}
