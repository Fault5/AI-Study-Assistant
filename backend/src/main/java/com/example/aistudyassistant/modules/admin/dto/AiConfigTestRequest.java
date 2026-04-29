package com.example.aistudyassistant.modules.admin.dto;

import lombok.Data;

@Data
public class AiConfigTestRequest {

    private String name;
    private String provider;
    private String baseUrl;
    private String apiKey;
    private String modelName;
    private java.math.BigDecimal temperature;
    private Integer maxTokens;
}
