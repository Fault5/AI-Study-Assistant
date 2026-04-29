package com.example.aistudyassistant.modules.studyclass.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ClassPostCreateRequest {

    @NotBlank(message = "帖子标题不能为空")
    private String title;

    @NotBlank(message = "帖子内容不能为空")
    private String content;
}
