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
    /** 题库中的题目 id（AI 生成后已沉淀入库）；null 表示本次是未入库存活题 */
    private Long questionId;
    private String type;
    private String stem;
    private List<ExerciseOptionResponse> options;
    private String correctAnswer;
    private String analysis;
    private String referenceAnswer;
}
