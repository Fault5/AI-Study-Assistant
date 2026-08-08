package com.example.aistudyassistant.modules.agent.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AgentChatRequest {

    @NotBlank(message = "消息内容不能为空")
    private String message;

    /** 可选：指定学科 ID */
    private Long subjectId;

    /** 可选：指定任务类型，默认 FREE_CHAT */
    private String taskType;

    /** 可选：会话 ID（AgentTask ID），传入则延续多轮对话 */
    private Long conversationId;
}
