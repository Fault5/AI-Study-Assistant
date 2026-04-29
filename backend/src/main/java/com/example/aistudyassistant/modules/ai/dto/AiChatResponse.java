package com.example.aistudyassistant.modules.ai.dto;

import lombok.Data;

import java.util.List;

@Data
public class AiChatResponse {

    private List<Choice> choices;

    @Data
    public static class Choice {
        private AiChatMessage message;
    }
}
