package com.example.aistudyassistant.modules.studyclass.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("class_challenge")
public class ClassChallenge {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long classId;
    private Long creatorId;
    private String title;
    private String description;
    private LocalDate deadline;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
