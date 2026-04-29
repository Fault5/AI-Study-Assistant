package com.example.aistudyassistant.modules.qa.dto.session;

import lombok.Data;

import java.util.List;

public @Data class ExerciseReviewContext {

    private String source;
    private Long subjectId;
    private String topic;
    private String difficulty;
    private String questionType;
    private Integer questionCount;
    private Integer totalCount;
    private Integer correctCount;
    private List<Long> exerciseIds;
    private List<ExerciseReviewQuestionItem> questionResults;
}
