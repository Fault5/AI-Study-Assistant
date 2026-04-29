package com.example.aistudyassistant.modules.exercise.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExerciseSubmitResponse {
    private List<Long> exerciseIds;
    private Integer totalCount;
    private Integer correctCount;
    private List<ExerciseQuestionResultResponse> questionResults;
}
