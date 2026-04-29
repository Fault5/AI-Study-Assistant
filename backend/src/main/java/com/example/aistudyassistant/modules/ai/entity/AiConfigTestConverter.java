package com.example.aistudyassistant.modules.ai.entity;

import java.math.BigDecimal;

public class AiConfigTestConverter {

    private AiConfigTestConverter() {
    }

    public static AiModelConfig from(String name,
                                     String provider,
                                     String baseUrl,
                                     String apiKey,
                                     String modelName,
                                     BigDecimal temperature,
                                     Integer maxTokens) {
        AiModelConfig config = new AiModelConfig();
        config.setName(name);
        config.setProvider(provider);
        config.setBaseUrl(baseUrl);
        config.setApiKey(apiKey);
        config.setModelName(modelName);
        config.setTemperature(temperature);
        config.setMaxTokens(maxTokens);
        config.setEnabled(0);
        return config;
    }
}
