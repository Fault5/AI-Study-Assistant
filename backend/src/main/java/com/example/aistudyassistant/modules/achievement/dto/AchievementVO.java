package com.example.aistudyassistant.modules.achievement.dto;

import lombok.Data;

@Data
public class AchievementVO {
    private Long id;
    private String code;
    private String name;
    private String description;
    private String iconUrl;
    private Integer pointsReward;
    private Integer earned;
    private String earnedAt;
}
