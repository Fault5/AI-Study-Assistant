package com.example.aistudyassistant.modules.admin.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AiModelConfigRequest {

    private Long id;

    @NotBlank(message = "配置名称不能为空")
    private String name;

    @NotBlank(message = "供应商不能为空")
    private String provider;

    @NotBlank(message = "baseUrl不能为空")
    private String baseUrl;

    @NotBlank(message = "apiKey不能为空")
    private String apiKey;

    @NotBlank(message = "模型名称不能为空")
    private String modelName;

    @NotNull(message = "temperature不能为空")
    @DecimalMin(value = "0.0", message = "temperature不能小于0")
    @DecimalMax(value = "2.0", message = "temperature不能大于2")
    private BigDecimal temperature;

    @NotNull(message = "maxTokens不能为空")
    private Integer maxTokens;

    @NotNull(message = "enabled不能为空")
    private Integer enabled;

    private String remark;
}
