package com.example.aistudyassistant.modules.qa.dto.session;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class QaSessionMessageRequest {

    private Long subjectId;

    @NotBlank(message = "消息内容不能为空")
    private String content;

    private List<String> imageUrls;

    private ExerciseReviewContext exerciseReviewContext;
}
