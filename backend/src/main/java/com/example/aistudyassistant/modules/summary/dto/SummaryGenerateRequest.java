package com.example.aistudyassistant.modules.summary.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SummaryGenerateRequest {

    @NotBlank(message = "周期类型不能为空")
    private String periodType;
}
