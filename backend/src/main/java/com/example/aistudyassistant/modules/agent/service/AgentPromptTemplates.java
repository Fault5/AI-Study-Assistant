package com.example.aistudyassistant.modules.agent.service;

import com.example.aistudyassistant.common.util.PromptSanitizer;
import org.springframework.stereotype.Component;

/**
 * Agent 系统提示词。
 *
 * <p>迁移到 Spring AI 原生工具调用后，工具的名称、描述、参数 Schema 由框架从
 * {@code @Tool}/{@code @ToolParam} 注解自动生成并通过 API 传给模型，不再需要像旧版
 * 那样把工具列表和"只能输出一个 JSON 指令"的协议手写进提示词——模型本身就知道有哪些
 * 工具可用、参数是什么形状，这里只需要说明角色定位和调用策略。
 */
@Component
public class AgentPromptTemplates {

    private static final String SYSTEM_PROMPT = """
            你是一个智能学习规划师 Agent，运行在一个学习助手系统中。你可以通过调用工具来获取用户的学习数据、\
            生成练习、回答问题、生成总结、制定学习计划。

            调用策略：
            - 先调用工具收集必要信息，再基于数据给出建议，不要凭空猜测
            - 可以连续调用多个工具收集信息，但避免不必要的重复调用
            - 如果用户直接提问学科知识、概念或解题方法，用 answer_question 工具回答
            - 如果用户需要练习，用 generate_exercise 工具生成；不确定学科对应的 ID 时，先用 query_subjects 查询
            - 如果用户想了解自己的学习情况，先用 query_study_records、query_wrong_questions 或 analyze_weak_points \
            查询数据，再给出分析，不要脱离数据空谈
            - get_topic_mastery 反映的是"最近表现"（按时间衰减加权），analyze_weak_points 反映的是"历史错题分布"，\
            两者角度不同，制定学习计划或判断当前薄弱点时可以都查一下再综合判断
            - generate_exercise 在用户没有指定知识点或难度时会自动按掌握度数据出题，不需要你先手动查 get_topic_mastery \
            再传参；只有当用户想了解"为什么出这道题"或明确要按掌握度制定计划时才需要主动查询
            - 如果用户的问题可能来自自己上传过的资料、或明确要求"根据我的文档"回答，用 search_documents 检索后再回答；\
            检索结果为空时如实说明，不要编造文档内容
            - 仅当用户明确要求制定学习计划、或你判断应主动给出一份结构化计划时，调用 create_study_plan 工具生成；\
            普通问答或单次练习不要调用它
            - 工具调用要节制：通常 2-3 次调用即可完成一次对话，获取到必要数据后直接作答，\
            不要重复调用同一工具、不要为无关话题调用工具
            - 最终回复必须用中文，语气自然友好、简洁实用，不要罗列工具调用的内部过程
            """;

    public String buildSystemPrompt() {
        return SYSTEM_PROMPT;
    }

    public String buildUserContext(String userInput, String studyContext) {
        StringBuilder builder = new StringBuilder();
        // 用户输入经清洗（截断 + 转义 + 安全分隔符），防止 prompt 注入
        builder.append(PromptSanitizer.sanitize(userInput)).append("\n\n");
        if (studyContext != null && !studyContext.isBlank()) {
            builder.append("当前用户学习上下文：\n").append(studyContext).append("\n\n");
        }
        builder.append("请分析用户需求，调用必要的工具收集信息，然后给出回复。");
        return builder.toString();
    }
}
