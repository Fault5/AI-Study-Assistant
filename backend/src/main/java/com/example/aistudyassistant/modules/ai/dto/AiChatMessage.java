package com.example.aistudyassistant.modules.ai.dto;

import lombok.Data;

@Data
public class AiChatMessage {

    private String role;
    private String content;

    public AiChatMessage() {
    }

    public AiChatMessage(String role, String content) {
        this.role = role;
        this.content = content;
    }
}
