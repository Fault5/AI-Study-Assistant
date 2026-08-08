package com.example.aistudyassistant.modules.agent.tool;

/**
 * 空标记接口：仅用于让 Spring 按类型收集全部工具 Bean（{@code List<AgentToolBean>}），
 * 传给 {@code ChatClient.prompt().tools(...)}。新增一个工具时只需实现该接口并加
 * {@code @Component}，不需要改动 {@code StudyAgentService} 的构造函数。
 *
 * <p>真正暴露给模型的名称、描述、参数由每个工具方法上的 {@code @Tool}/{@code @ToolParam}
 * 注解决定，这里不声明任何方法。
 */
public interface AgentToolBean {
}
