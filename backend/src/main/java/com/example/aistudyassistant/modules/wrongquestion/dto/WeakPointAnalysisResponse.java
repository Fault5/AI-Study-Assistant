package com.example.aistudyassistant.modules.wrongquestion.dto;

import lombok.Data;
import java.util.List;

@Data
public class WeakPointAnalysisResponse {
    private List<SubjectWeakPoint> subjectDistribution;
    private List<TypeWeakPoint> typeDistribution;
    private String aiAdvice;

    @Data
    public static class SubjectWeakPoint {
        private String subjectName;
        private long wrongCount;
    }

    @Data
    public static class TypeWeakPoint {
        private String questionType;
        private long wrongCount;
    }
}
