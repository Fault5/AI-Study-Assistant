package com.example.aistudyassistant.modules.wrongquestion.dto;

import com.example.aistudyassistant.modules.exercise.dto.ExerciseOptionResponse;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class WrongQuestionRedoResponse {

    private Integer totalCount;
    private Integer correctCount;
    private Long paperId;
    private List<RedoResultItem> results;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RedoResultItem {
        private Long wrongQuestionId;
        private String questionStem;
        private String questionType;
        private List<ExerciseOptionResponse> options;
        private String userAnswer;
        private String correctAnswer;
        private String analysis;
        private Boolean correct;
        private Long exerciseRecordId;
        /** 简答题 AI 评分（0-100），其他题型为 null */
        private Integer score;
        /** 简答题 AI 点评，其他题型为 null */
        private String evaluationComment;
    }
}
