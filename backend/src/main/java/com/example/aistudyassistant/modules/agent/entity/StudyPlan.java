package com.example.aistudyassistant.modules.agent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("study_plan")
public class StudyPlan {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long agentTaskId;

    /** 计划内容 JSON（StudyPlanResponse 序列化） */
    private String planJson;

    /** ACTIVE / COMPLETED / ARCHIVED */
    private String status;

    /** 由数据库 DEFAULT CURRENT_TIMESTAMP 填充，Java 侧无需赋值，与项目其余实体保持一致 */
    private LocalDateTime createTime;

    /** 由数据库 DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP 填充 */
    private LocalDateTime updateTime;
}
