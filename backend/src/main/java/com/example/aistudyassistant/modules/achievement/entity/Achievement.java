package com.example.aistudyassistant.modules.achievement.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("achievement")
public class Achievement {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String description;
    private String iconUrl;
    private Integer pointsReward;
    private String conditionType;
    private Integer conditionValue;
    private LocalDateTime createdAt;
    private LocalDateTime updateTime;
}
