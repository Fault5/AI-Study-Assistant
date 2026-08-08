package com.example.aistudyassistant.modules.agent.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StudyPlanResponse {

    private String title;

    private String summary;

    private List<PlanStep> steps;

    private List<String> suggestions;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PlanStep {
        private int order;
        private String action;          // EXERCISE / REVIEW / QA / DOCUMENT
        private String description;
        private String subjectName;
        private String topic;
        private String difficulty;
        private Integer questionCount;
        private Long exercisePaperId;   // 如果直接生成了练习
    }
}
