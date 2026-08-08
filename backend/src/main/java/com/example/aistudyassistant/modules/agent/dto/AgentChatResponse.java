package com.example.aistudyassistant.modules.agent.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AgentChatResponse {

    private Long taskId;

    private String taskType;

    /** Agent 最终回复文本 */
    private String reply;

    /** 思考过程步骤 */
    private List<AgentStepResponse> steps;

    /** 生成的学习计划（如果有） */
    private StudyPlanResponse studyPlan;

    private String status;

    private LocalDateTime createTime;
}
