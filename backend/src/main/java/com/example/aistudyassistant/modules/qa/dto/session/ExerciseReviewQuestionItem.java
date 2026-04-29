package com.example.aistudyassistant.modules.qa.dto.session;

import lombok.Data;

public @Data class ExerciseReviewQuestionItem {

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
