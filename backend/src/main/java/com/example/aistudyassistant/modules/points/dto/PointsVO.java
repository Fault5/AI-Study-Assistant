package com.example.aistudyassistant.modules.points.dto;

import lombok.Data;

@Data
public class PointsVO {
    private Long userId;
    private Integer points;
    private Integer level;
    private String levelTitle;
    private Integer totalPoints;
    private Integer nextLevelPoints;
    private Double progress;
}
