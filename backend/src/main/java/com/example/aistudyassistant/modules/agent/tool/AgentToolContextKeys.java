package com.example.aistudyassistant.modules.agent.tool;

/**
 * {@link org.springframework.ai.chat.model.ToolContext} 中约定的键名。
 *
 * <p>ToolContext 的内容不会出现在暴露给模型的工具 JSON Schema 里，只在服务端方法体内可见——
 * 因此 userId 必须通过这里传递，而不能作为 {@code @ToolParam}，否则模型有能力在参数里
 * 编造别的用户 ID，越权访问他人数据。
 */
public final class AgentToolContextKeys {

    public static final String USER_ID = "userId";
    public static final String STEP_RECORDER = "stepRecorder";

    private AgentToolContextKeys() {
    }
}
