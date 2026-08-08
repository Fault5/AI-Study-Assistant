package com.example.aistudyassistant.modules.agent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("agent_task")
public class AgentTask {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** STUDY_PLAN / SMART_REVIEW / WEAK_ANALYSIS / FREE_CHAT */
    private String taskType;

    private String userInput;

    /** Agent 思考过程 JSON 数组 */
    private String agentThinking;

    /** Agent 最终输出 */
    private String agentResult;

    /** 调用的工具列表 JSON */
    private String toolsCalled;

    /** 对话历史 JSON（支持多轮对话） */
    private String conversationHistory;

    /** PENDING / RUNNING / COMPLETED / FAILED */
    private String status;

    /** 由数据库 DEFAULT CURRENT_TIMESTAMP 填充，Java 侧无需赋值，与项目其余实体保持一致 */
    private LocalDateTime createTime;

    /** 由数据库 DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP 填充 */
    private LocalDateTime updateTime;
}
