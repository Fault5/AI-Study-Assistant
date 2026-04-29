package com.example.aistudyassistant.modules.points.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("level_config")
public class LevelConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer level;
    private Integer minPoints;
    private Integer maxPoints;
    private String title;
    private LocalDateTime createdAt;
}
