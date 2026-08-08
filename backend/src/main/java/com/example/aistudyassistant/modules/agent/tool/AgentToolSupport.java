package com.example.aistudyassistant.modules.agent.tool;

import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.agent.service.AgentStepRecorder;
import org.springframework.ai.chat.model.ToolContext;

/**
 * 从 {@link ToolContext} 中提取当前用户与步骤记录器的公共逻辑，避免每个工具类重复同样的取值代码。
 */
final class AgentToolSupport {

    private AgentToolSupport() {
    }

    static Long currentUserId(ToolContext toolContext) {
        Object value = toolContext == null ? null : toolContext.getContext().get(AgentToolContextKeys.USER_ID);
        if (!(value instanceof Long userId)) {
            throw new BusinessException(401, "Agent 工具调用缺少用户身份");
        }
        return userId;
    }

    static AgentStepRecorder recorder(ToolContext toolContext) {
        Object value = toolContext == null ? null : toolContext.getContext().get(AgentToolContextKeys.STEP_RECORDER);
        if (!(value instanceof AgentStepRecorder recorder)) {
            throw new BusinessException(500, "Agent 工具调用缺少步骤记录器");
        }
        return recorder;
    }
}
