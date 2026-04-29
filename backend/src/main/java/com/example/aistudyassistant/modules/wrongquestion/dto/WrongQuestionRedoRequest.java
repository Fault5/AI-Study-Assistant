package com.example.aistudyassistant.modules.wrongquestion.dto;

import lombok.Data;

import java.util.List;

@Data
public class WrongQuestionRedoRequest {

    /** 要重做的错题 ID 列表 */
    private List<Long> ids;

    /** 用户提交的答案列表 */
    private List<AnswerItem> answers;

    @Data
    public static class AnswerItem {
        private Long wrongQuestionId;
        private String userAnswer;
    }
}
