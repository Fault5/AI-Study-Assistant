package com.example.aistudyassistant.modules.studyclass.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("class_post")
public class ClassPost {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long classId;
    private Long userId;
    private String title;
    private String content;
    private String postType;
    private String exerciseConfigJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
