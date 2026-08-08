package com.example.aistudyassistant.modules.agent.service;

import com.example.aistudyassistant.modules.agent.dto.AgentStepResponse;
import com.example.aistudyassistant.modules.agent.dto.StudyPlanResponse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 记录一次 Agent 对话中实际发生的工具调用，供前端"思考过程"展示与任务类型推断使用。
 *
 * <p>原来的手写 ReAct 循环里，Think/Act/Observe 步骤是主循环自己拼出来的；改用 Spring AI
 * 原生工具调用后，循环由框架内部执行，服务层看不到中间过程——所以改为每个 {@code @Tool}
 * 方法在执行时主动记录一笔，执行完之后由 {@link StudyAgentService} 读出汇总。
 *
 * <p>非 Spring Bean：每次对话请求各自 new 一个实例，通过 ToolContext 传给本轮用到的工具，
 * 请求之间互不影响，因此用普通 {@link ArrayList} 而非并发容器即可（同一请求内的工具调用
 * 由 Spring AI 顺序执行，不存在跨线程并发写入）。
 */
public final class AgentStepRecorder {

    /** 单步工具结果的最大长度，防止超大 JSON 撑爆 agent_thinking 的 TEXT(64KB) */
    private static final int MAX_STEP_RESULT_CHARS = 4_000;

    private final List<AgentStepResponse> steps = new ArrayList<>();
    private StudyPlanResponse studyPlan;

    public void record(String toolName, String toolInputJson, String toolResultJson) {
        steps.add(new AgentStepResponse("ACT", "调用工具: " + toolName, toolName,
                truncate(toolInputJson), truncate(toolResultJson)));
    }

    private String truncate(String text) {
        if (text == null || text.length() <= MAX_STEP_RESULT_CHARS) {
            return text;
        }
        return text.substring(0, MAX_STEP_RESULT_CHARS) + "...(内容过长已截断)";
    }

    public void setStudyPlan(StudyPlanResponse plan) {
        this.studyPlan = plan;
    }

    public boolean toolWasCalled(String toolName) {
        return steps.stream().anyMatch(step -> toolName.equals(step.getToolName()));
    }

    public List<AgentStepResponse> getSteps() {
        return Collections.unmodifiableList(steps);
    }

    public StudyPlanResponse getStudyPlan() {
        return studyPlan;
    }
}
