package com.example.aistudyassistant.modules.agent.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AgentStepResponse {

    /** THINK / ACT / OBSERVE */
    private String type;

    /** 思考内容或行动描述 */
    private String content;

    /** 工具名称（仅 ACT 步骤） */
    private String toolName;

    /** 工具输入参数 JSON（仅 ACT 步骤） */
    private String toolInput;

    /** 工具返回结果（仅 OBSERVE 步骤） */
    private String toolResult;
}
