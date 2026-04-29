package com.example.aistudyassistant.modules.wrongquestion.dto;

import com.example.aistudyassistant.modules.exercise.dto.ExerciseOptionResponse;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WrongQuestionResponse {
    private Long id;
    private Long subjectId;
    private String subjectName;
    private String questionType;
    private String questionStem;
    private List<ExerciseOptionResponse> options;
    private String userAnswer;
    private String correctAnswer;
    private String analysis;
    private Integer mastered;
    private Integer wrongCount;
    private Integer reviewCount;
    private LocalDate nextReviewDate;
    private Long sourceExerciseId;
    private LocalDateTime createTime;
}
