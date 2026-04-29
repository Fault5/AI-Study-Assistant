package com.example.aistudyassistant.modules.qa.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class QaAskRequest {

    private Long subjectId;

    @NotBlank(message = "问题不能为空")
    private String question;

    private List<String> imageUrls;
}
