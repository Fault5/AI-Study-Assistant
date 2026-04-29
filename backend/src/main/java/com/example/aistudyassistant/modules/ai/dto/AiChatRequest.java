package com.example.aistudyassistant.modules.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class AiChatRequest {

    private String model;
    private List<AiChatMessage> messages;
    private BigDecimal temperature;

    @JsonProperty("max_tokens")
    private Integer maxTokens;

    private Boolean stream;
}
