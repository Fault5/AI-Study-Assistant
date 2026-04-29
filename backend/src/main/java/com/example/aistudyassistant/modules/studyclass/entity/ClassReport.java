package com.example.aistudyassistant.modules.studyclass.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("class_report")
public class ClassReport {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long classId;
    private String reportType;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String contentJson;
    private LocalDateTime createdAt;
}
