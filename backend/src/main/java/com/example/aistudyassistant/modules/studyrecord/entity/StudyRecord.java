package com.example.aistudyassistant.modules.studyrecord.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("study_record")
public class StudyRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String bizType;
    private Long bizId;
    private LocalDate bizDate;
    private String actionDesc;
    private Integer durationMinutes;
    private String metadataJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
