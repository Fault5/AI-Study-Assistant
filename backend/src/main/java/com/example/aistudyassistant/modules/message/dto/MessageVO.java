package com.example.aistudyassistant.modules.message.dto;

import lombok.Data;

@Data
public class MessageVO {
    private Long id;
    private String type;
    private String title;
    private String content;
    private Long relatedId;
    private String relatedType;
    private Integer isRead;
    private String createTime;
}
