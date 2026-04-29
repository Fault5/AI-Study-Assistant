package com.example.aistudyassistant.modules.exercise.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ExerciseQuestionResponse {
    private Integer index;
    private String type;
    private String stem;
    private List<ExerciseOptionResponse> options;
    private String correctAnswer;
    private String analysis;
    private String referenceAnswer;
}
