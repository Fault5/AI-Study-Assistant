package com.example.aistudyassistant.modules.subject.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SubjectSaveRequest {

    @NotBlank(message = "学科名称不能为空")
    private String name;

    private String description;

    @NotNull(message = "排序不能为空")
    private Integer sortOrder;

    @NotNull(message = "启用状态不能为空")
    private Integer enabled;
}
