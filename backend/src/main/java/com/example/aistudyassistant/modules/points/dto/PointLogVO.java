package com.example.aistudyassistant.modules.points.dto;

import lombok.Data;

@Data
public class PointLogVO {
    private Long id;
    private Integer points;
    private String type;
    private String description;
    private String createdAt;
}
