package com.example.aistudyassistant.modules.message.dto;

import lombok.Data;

@Data
public class UnreadCountVO {
    private Long total;
    private Long remind;
    private Long achievement;
    private Long system;
    private Long review;
}
