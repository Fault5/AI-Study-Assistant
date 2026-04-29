package com.example.aistudyassistant.modules.message.dto;

import lombok.Data;

import java.util.List;

@Data
public class SendMessageRequest {
    private String title;
    private String content;
    private String type = "SYSTEM";
    private List<Long> userIds;
    private String targetRole;
}
