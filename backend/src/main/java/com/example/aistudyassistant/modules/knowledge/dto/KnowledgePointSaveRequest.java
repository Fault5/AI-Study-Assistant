package com.example.aistudyassistant.modules.knowledge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class KnowledgePointSaveRequest {

    @NotNull(message = "学科不能为空")
    private Long subjectId;

    @NotBlank(message = "知识点名称不能为空")
    private String name;

    private String description;

    private Integer sortOrder = 0;

    private Integer enabled = 1;
}
