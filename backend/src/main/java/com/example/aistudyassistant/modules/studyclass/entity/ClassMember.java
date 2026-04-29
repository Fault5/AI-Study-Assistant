package com.example.aistudyassistant.modules.studyclass.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("class_member")
public class ClassMember {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long classId;
    private Long userId;
    private String role;
    private LocalDateTime joinedAt;
}
