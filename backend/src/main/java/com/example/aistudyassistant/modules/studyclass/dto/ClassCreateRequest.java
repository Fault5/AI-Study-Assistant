package com.example.aistudyassistant.modules.studyclass.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ClassCreateRequest {
    @NotBlank(message = "班级名称不能为空")
    @Size(max = 100, message = "班级名称不能超过100字符")
    private String name;

    @Size(max = 500, message = "班级描述不能超过500字符")
    private String description;
}
