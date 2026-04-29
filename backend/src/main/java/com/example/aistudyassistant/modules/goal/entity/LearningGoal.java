package com.example.aistudyassistant.modules.goal.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("learning_goal")
public class LearningGoal {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Integer weeklyExerciseTarget;
    private Integer weeklyStudyMinutesTarget;
    private String note;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
