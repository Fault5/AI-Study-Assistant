package com.example.aistudyassistant.modules.exercise.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ExerciseRecommendResponse {
    private List<String> recommendedQuestionTypes;
    private String recommendedDifficulty;
    private Map<String, Integer> difficultyDistribution;
    private String reason;
}
