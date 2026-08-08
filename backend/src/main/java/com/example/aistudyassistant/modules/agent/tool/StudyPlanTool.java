package com.example.aistudyassistant.modules.agent.tool;

import com.example.aistudyassistant.modules.agent.dto.StudyPlanResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 把"生成结构化学习计划"从旧版协议里"finish 指令携带 studyPlan 字段"的写法，
 * 迁移成一次正规的工具调用——模型主动决定何时调用，而不是被要求在最终答复的信封里
 * 塞入一段特殊 JSON。
 *
 * <p>stepsJson 沿用旧版 system prompt 已经验证过的嵌套 JSON 结构（对象数组），
 * 而不是让框架自动为嵌套 POJO 生成参数 Schema——这是本项目里已经被验证足够可靠的
 * 生成方式（练习出题、错题解析等都是同样的"模型产出 JSON 字符串，服务端解析"模式），
 * 比依赖框架对深层嵌套参数的 Schema 生成更稳妥。
 */
@Component
public class StudyPlanTool implements AgentToolBean {

    private static final Logger log = LoggerFactory.getLogger(StudyPlanTool.class);

    private final ObjectMapper objectMapper;

    public StudyPlanTool(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Tool(name = "create_study_plan", description = "在收集完用户的学习目标、薄弱点、错题等信息后，生成一份结构化的学习计划并展示给用户。"
            + "仅当用户明确要求制定学习计划、或 Agent 判断应主动给出计划时调用；普通问答或单次练习不要调用。")
    public String createStudyPlan(
            @ToolParam(description = "计划标题，例如“本周数据结构强化计划”") String title,
            @ToolParam(description = "计划概述，一到两句话") String summary,
            @ToolParam(description = "计划步骤，JSON 数组字符串，每个元素形如 "
                    + "{\"order\":1,\"action\":\"EXERCISE或REVIEW或QA或DOCUMENT\",\"description\":\"做10道数据结构选择题\","
                    + "\"subjectName\":\"数据结构\",\"topic\":\"树\",\"difficulty\":\"中等\",\"questionCount\":10}；"
                    + "除 order、action、description 外其余字段可省略") String stepsJson,
            @ToolParam(description = "给用户的额外建议列表，JSON 数组字符串，每个元素是建议文本，"
                    + "例如 [\"先巩固薄弱章节\",\"每天做10道题\"]；可省略") String suggestionsJson,
            ToolContext toolContext) {
        StudyPlanResponse plan = new StudyPlanResponse();
        plan.setTitle(title);
        plan.setSummary(summary);
        plan.setSuggestions(parseSuggestions(suggestionsJson));
        plan.setSteps(parseSteps(stepsJson));

        AgentToolSupport.recorder(toolContext).setStudyPlan(plan);

        String resultJson = toJson(Map.of(
                "status", "created",
                "stepCount", plan.getSteps().size()));
        AgentToolSupport.recorder(toolContext).record("create_study_plan",
                toJson(Map.of("title", String.valueOf(title))), resultJson);
        return resultJson;
    }

    private List<StudyPlanResponse.PlanStep> parseSteps(String stepsJson) {
        if (!StringUtils.hasText(stepsJson)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(stepsJson,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, StudyPlanResponse.PlanStep.class));
        } catch (Exception e) {
            log.warn("解析学习计划步骤失败，将忽略步骤明细: {}", e.getMessage());
            return List.of();
        }
    }

    private List<String> parseSuggestions(String suggestionsJson) {
        if (!StringUtils.hasText(suggestionsJson)) {
            return List.of();
        }
        String text = suggestionsJson.trim();
        try {
            return objectMapper.readValue(text,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (Exception e) {
            log.warn("解析额外建议失败，将尝试宽松解析: {}", e.getMessage());
        }
        // 模型偶尔会在数组元素之间漏掉逗号（中文文本场景较常见），
        // 宽松兜底：直接抽取所有被引号包裹的文本片段，找不到时再按行拆分。
        List<String> result = new ArrayList<>();
        Matcher matcher = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(text);
        while (matcher.find()) {
            String item = matcher.group(1).trim();
            if (!item.isEmpty()) {
                result.add(item);
            }
        }
        if (!result.isEmpty()) {
            return result;
        }
        for (String line : text.split("\\r?\\n")) {
            String item = line.trim();
            if (!item.isEmpty()) {
                result.add(item);
            }
        }
        return result;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{\"error\":\"序列化失败\"}";
        }
    }
}
