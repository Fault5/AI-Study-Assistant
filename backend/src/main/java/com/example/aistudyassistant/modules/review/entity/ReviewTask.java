package com.example.aistudyassistant.modules.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("review_task")
public class ReviewTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long wrongQuestionId;
    private LocalDateTime scheduledAt;
    private Integer reminded;
    private LocalDateTime remindedAt;
    private LocalDateTime createTime;
}
