package com.example.aistudyassistant.modules.studyclass.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("study_class")
public class StudyClass {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String description;
    private String inviteCode;
    private Long creatorId;
    private Integer memberCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
