package com.example.aistudyassistant.modules.exercise.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ExerciseGenerateResponse {
    private Long subjectId;
    private String subjectName;
    private String topic;
    private String questionType;
    private List<String> questionTypes;
    private String difficulty;
    private Integer questionCount;
    private Map<String, Integer> recommendedDifficultyDistribution;
    private String mode;
    private Integer timeLimitSeconds;
    private List<ExerciseQuestionResponse> questions;
}
