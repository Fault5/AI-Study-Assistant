package com.example.aistudyassistant.modules.agent.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.agent.dto.AgentChatRequest;
import com.example.aistudyassistant.modules.agent.dto.AgentChatResponse;
import com.example.aistudyassistant.modules.agent.dto.AgentStepResponse;
import com.example.aistudyassistant.modules.agent.dto.StudyPlanResponse;
import com.example.aistudyassistant.modules.agent.entity.AgentTask;
import com.example.aistudyassistant.modules.agent.entity.StudyPlan;
import com.example.aistudyassistant.modules.agent.mapper.AgentTaskMapper;
import com.example.aistudyassistant.modules.agent.mapper.StudyPlanMapper;
import com.example.aistudyassistant.modules.agent.tool.AgentToolBean;
import com.example.aistudyassistant.modules.agent.tool.AgentToolContextKeys;
import com.example.aistudyassistant.modules.ai.dto.AiChatMessage;
import com.example.aistudyassistant.modules.ai.service.AiChatClientFactory;
import com.example.aistudyassistant.modules.ai.service.AiConfigService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Agent 对话编排服务。
 *
 * <p>原来的实现是手写 ReAct 循环（{@code AgentExecutor}）：要求模型每一步只输出一个 JSON
 * 指令，再用花括号深度扫描器把它抠出来解析，格式一跑偏这轮就废。现在改为 Spring AI 原生的
 * 工具调用：把 {@link AgentToolBean} 收集到的工具 Bean 交给 {@link ChatClient}，模型能否
 * 调用工具、调用哪个、参数是什么，由模型 API 原生支持的 function calling 机制保证，服务层
 * 只需要发起一次 {@code call()}，框架自己完成"思考-调用-观察"的内部循环。
 */
@Service
public class StudyAgentService {

    private static final Logger log = LoggerFactory.getLogger(StudyAgentService.class);

    /** 与旧版 trimContext 的窗口大小保持一致：最近 3 轮对话（6 条消息）。 */
    private static final int MAX_HISTORY_MESSAGES = 6;

    /** 历史消息总字符预算：超出时从最早的整轮开始丢弃，防止长回复把上下文撑爆 */
    private static final int MAX_HISTORY_CHARS = 20_000;

    /** 单条消息最大长度：agentResult/agentThinking 要落库 TEXT(64KB)，且过长会浪费上下文 */
    private static final int MAX_MESSAGE_CHARS = 6_000;

    private final AiChatClientFactory chatClientFactory;
    private final AiConfigService aiConfigService;
    private final AgentPromptTemplates promptTemplates;
    private final AgentContextBuilder contextBuilder;
    private final AgentTaskMapper agentTaskMapper;
    private final StudyPlanMapper studyPlanMapper;
    private final ObjectMapper objectMapper;
    private final List<AgentToolBean> tools;

    public StudyAgentService(AiChatClientFactory chatClientFactory,
                             AiConfigService aiConfigService,
                             AgentPromptTemplates promptTemplates,
                             AgentContextBuilder contextBuilder,
                             AgentTaskMapper agentTaskMapper,
                             StudyPlanMapper studyPlanMapper,
                             ObjectMapper objectMapper,
                             List<AgentToolBean> tools) {
        this.chatClientFactory = chatClientFactory;
        this.aiConfigService = aiConfigService;
        this.promptTemplates = promptTemplates;
        this.contextBuilder = contextBuilder;
        this.agentTaskMapper = agentTaskMapper;
        this.studyPlanMapper = studyPlanMapper;
        this.objectMapper = objectMapper;
        this.tools = tools;
    }

    public AgentChatResponse chat(Long userId, AgentChatRequest request) {
        AgentTask task = loadOrCreateTask(userId, request);
        List<AiChatMessage> history = loadHistory(task);

        String studyContext = contextBuilder.buildContext(userId);
        String userMessage = promptTemplates.buildUserContext(request.getMessage(), studyContext);

        AgentStepRecorder recorder = new AgentStepRecorder();
        String reply;
        String status;
        try {
            reply = executeChat(userMessage, history, userId, recorder);
            status = "COMPLETED";
        } catch (BusinessException e) {
            // 业务异常（如"未启用任何AI模型配置"）语义明确，直接透出给用户
            throw e;
        } catch (Exception e) {
            log.error("Agent 对话失败，userId={}", userId, e);
            reply = "抱歉，处理过程中出现了错误，请稍后重试。";
            status = "FAILED";
        }

        String taskType = inferTaskType(recorder);
        StudyPlanResponse studyPlan = "STUDY_PLAN".equals(taskType) ? recorder.getStudyPlan() : null;

        persistTask(task, request.getMessage(), reply, recorder, status, history);
        if (studyPlan != null) {
            persistStudyPlan(userId, task.getId(), studyPlan);
        }

        return buildResponse(task, taskType, reply, recorder.getSteps(), studyPlan, status);
    }

    private String executeChat(String userMessage, List<AiChatMessage> history, Long userId, AgentStepRecorder recorder) {
        ChatClient chatClient = chatClientFactory.resolve(aiConfigService.getEnabledConfig());

        List<Message> promptMessages = new ArrayList<>();
        promptMessages.add(new SystemMessage(promptTemplates.buildSystemPrompt()));
        for (AiChatMessage message : history) {
            promptMessages.add(toSpringAiMessage(message));
        }
        promptMessages.add(new UserMessage(userMessage));

        Map<String, Object> toolContext = Map.of(
                AgentToolContextKeys.USER_ID, userId,
                AgentToolContextKeys.STEP_RECORDER, recorder);

        String content = chatClient.prompt()
                .messages(promptMessages)
                .tools(tools.toArray())
                .toolContext(toolContext)
                .call()
                .content();

        if (!StringUtils.hasText(content)) {
            throw new BusinessException(502, "AI服务返回内容为空");
        }
        return content;
    }

    private AgentTask loadOrCreateTask(Long userId, AgentChatRequest request) {
        if (request.getConversationId() != null) {
            AgentTask existing = agentTaskMapper.selectById(request.getConversationId());
            if (existing != null && existing.getUserId().equals(userId)) {
                existing.setUserInput(request.getMessage());
                existing.setStatus("RUNNING");
                return existing;
            }
        }
        AgentTask task = new AgentTask();
        task.setUserId(userId);
        task.setTaskType(request.getTaskType() != null ? request.getTaskType() : "FREE_CHAT");
        task.setUserInput(request.getMessage());
        task.setStatus("RUNNING");
        agentTaskMapper.insert(task);
        return task;
    }

    /**
     * 加载多轮对话历史。新建任务的 conversationHistory 字段本身就是 null，因此新建、
     * 延续两种情况都能走同一套逻辑，无需分支。
     */
    private List<AiChatMessage> loadHistory(AgentTask task) {
        if (!StringUtils.hasText(task.getConversationHistory())) {
            return List.of();
        }
        try {
            List<AiChatMessage> saved = objectMapper.readValue(task.getConversationHistory(),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, AiChatMessage.class));
            return trimToWindow(saved);
        } catch (Exception e) {
            log.warn("解析历史对话失败，将作为新会话处理: {}", e.getMessage());
            return List.of();
        }
    }

    private void persistTask(AgentTask task, String userMessage, String reply, AgentStepRecorder recorder,
                             String status, List<AiChatMessage> history) {
        task.setAgentThinking(stepsToJson(recorder.getSteps()));
        task.setAgentResult(truncate(reply));
        task.setToolsCalled(toolNamesToJson(recorder.getSteps()));
        task.setStatus(status);

        List<AiChatMessage> updatedHistory = new ArrayList<>(history);
        updatedHistory.add(new AiChatMessage("user", truncate(userMessage)));
        if ("COMPLETED".equals(status)) {
            // 失败的回复没有参考价值，还容易让模型误以为"上次已经回复过"，故不写入历史
            updatedHistory.add(new AiChatMessage("assistant", truncate(reply)));
        }
        String historyJson = historyToJson(trimToBudget(trimToWindow(updatedHistory)));
        if (historyJson != null) {
            task.setConversationHistory(historyJson);
        }

        agentTaskMapper.updateById(task);
    }

    private void persistStudyPlan(Long userId, Long taskId, StudyPlanResponse studyPlan) {
        try {
            // 同一任务里重复调用 create_study_plan 时，旧计划作废，避免 ACTIVE 计划越堆越多
            StudyPlan oldPlan = studyPlanMapper.selectOne(new LambdaQueryWrapper<StudyPlan>()
                    .eq(StudyPlan::getAgentTaskId, taskId)
                    .eq(StudyPlan::getStatus, "ACTIVE")
                    .last("limit 1"));
            if (oldPlan != null) {
                oldPlan.setStatus("SUPERSEDED");
                studyPlanMapper.updateById(oldPlan);
            }
            StudyPlan plan = new StudyPlan();
            plan.setUserId(userId);
            plan.setAgentTaskId(taskId);
            plan.setStatus("ACTIVE");
            plan.setPlanJson(objectMapper.writeValueAsString(studyPlan));
            studyPlanMapper.insert(plan);
        } catch (Exception e) {
            log.warn("持久化学习计划失败，taskId={}: {}", taskId, e.getMessage());
        }
    }

    private String inferTaskType(AgentStepRecorder recorder) {
        if (recorder.getStudyPlan() != null) {
            return "STUDY_PLAN";
        }
        if (recorder.toolWasCalled("get_due_reviews")) {
            return "SMART_REVIEW";
        }
        if (recorder.toolWasCalled("analyze_weak_points")) {
            return "WEAK_ANALYSIS";
        }
        return "FREE_CHAT";
    }

    private AgentChatResponse buildResponse(AgentTask task, String taskType, String reply,
                                            List<AgentStepResponse> steps, StudyPlanResponse studyPlan, String status) {
        AgentChatResponse response = new AgentChatResponse();
        response.setTaskId(task.getId());
        response.setTaskType(taskType);
        response.setReply(reply);
        response.setSteps(steps);
        response.setStudyPlan(studyPlan);
        response.setStatus(status);
        response.setCreateTime(task.getCreateTime());
        return response;
    }

    private List<AiChatMessage> trimToWindow(List<AiChatMessage> messages) {
        if (messages.size() <= MAX_HISTORY_MESSAGES) {
            return messages;
        }
        return new ArrayList<>(messages.subList(messages.size() - MAX_HISTORY_MESSAGES, messages.size()));
    }

    /** 字符预算裁剪：从最早的整轮（相邻 user+assistant 成对）开始丢弃，直到总长度不超预算 */
    private List<AiChatMessage> trimToBudget(List<AiChatMessage> messages) {
        List<AiChatMessage> result = new ArrayList<>(messages);
        int total = result.stream().mapToInt(m -> content(m).length()).sum();
        while (total > MAX_HISTORY_CHARS && result.size() > 1) {
            AiChatMessage removed = result.remove(0);
            total -= content(removed).length();
        }
        return result;
    }

    private String content(AiChatMessage message) {
        return message.getContent() == null ? "" : message.getContent();
    }

    private String truncate(String text) {
        if (text == null) {
            return null;
        }
        return text.length() <= MAX_MESSAGE_CHARS
                ? text
                : text.substring(0, MAX_MESSAGE_CHARS) + "...(内容过长已截断)";
    }

    private Message toSpringAiMessage(AiChatMessage message) {
        String content = message.getContent() == null ? "" : message.getContent();
        String role = message.getRole() == null ? "user" : message.getRole().trim().toLowerCase();
        return switch (role) {
            case "assistant" -> new AssistantMessage(content);
            case "system" -> new SystemMessage(content);
            default -> new UserMessage(content);
        };
    }

    private String stepsToJson(List<AgentStepResponse> steps) {
        try {
            return objectMapper.writeValueAsString(steps);
        } catch (Exception e) {
            return "[]";
        }
    }

    private String toolNamesToJson(List<AgentStepResponse> steps) {
        List<String> names = steps.stream()
                .map(AgentStepResponse::getToolName)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        try {
            return objectMapper.writeValueAsString(names);
        } catch (Exception e) {
            return "[]";
        }
    }

    private String historyToJson(List<AiChatMessage> history) {
        try {
            return objectMapper.writeValueAsString(history);
        } catch (Exception e) {
            log.warn("序列化对话历史失败: {}", e.getMessage());
            return null;
        }
    }
}
