package com.example.aistudyassistant.modules.studyclass.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("class_challenge_submission")
public class ClassChallengeSubmission {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long classId;
    private Long challengeId;
    private Long userId;
    private Integer score;
    private String comment;
    private LocalDateTime submitTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
