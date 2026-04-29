package com.example.aistudyassistant.modules.qa.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("qa_session")
public class QaSession {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long subjectId;
    private String subjectSource;
    private String title;
    private LocalDateTime lastMessageAt;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
