package com.example.aistudyassistant.modules.agent.tool;

import com.example.aistudyassistant.modules.mastery.dto.TopicMastery;
import com.example.aistudyassistant.modules.mastery.service.KnowledgeMasteryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 基于练习历史的知识点掌握度评估，与 {@link WeakPointAnalysisTool} 是互补而非重复的信号：
 * 后者是"错题本里哪类错题最多"的静态分布快照；这个工具是"最近一段时间的正确率走势"，
 * 按时间衰减加权，能反映"最近是否有进步"，而不只是历史累计的错题数量。
 */
@Component
public class TopicMasteryQueryTool implements AgentToolBean {

    private final KnowledgeMasteryService masteryService;
    private final ObjectMapper objectMapper;

    public TopicMasteryQueryTool(KnowledgeMasteryService masteryService, ObjectMapper objectMapper) {
        this.masteryService = masteryService;
        this.objectMapper = objectMapper;
    }

    @Tool(name = "get_topic_mastery", description = "查询用户在各知识点上的掌握度评估（基于练习正确率、按时间衰减加权，最近表现权重更高）。"
            + "用于判断用户当前最薄弱的知识点、或制定学习计划/出题时参考真实掌握情况，而不是只看错题数量。")
    public String getTopicMastery(
            @ToolParam(description = "按学科ID筛选，不传则统计该用户全部学科", required = false) Long subjectId,
            ToolContext toolContext) {
        Long userId = AgentToolSupport.currentUserId(toolContext);
        List<TopicMastery> mastery = masteryService.computeMastery(userId, subjectId);

        String resultJson = toJson(Map.of(
                "topicCount", mastery.size(),
                "topics", mastery));
        AgentToolSupport.recorder(toolContext).record("get_topic_mastery",
                toJson(Map.of("subjectId", String.valueOf(subjectId))), resultJson);
        return resultJson;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{\"error\":\"序列化失败\"}";
        }
    }
}
