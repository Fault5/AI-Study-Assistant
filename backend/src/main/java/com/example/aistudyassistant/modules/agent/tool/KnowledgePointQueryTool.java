package com.example.aistudyassistant.modules.agent.tool;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.modules.knowledge.entity.KnowledgePoint;
import com.example.aistudyassistant.modules.knowledge.mapper.KnowledgePointMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class KnowledgePointQueryTool implements AgentToolBean {

    private final KnowledgePointMapper knowledgePointMapper;
    private final ObjectMapper objectMapper;

    public KnowledgePointQueryTool(KnowledgePointMapper knowledgePointMapper, ObjectMapper objectMapper) {
        this.knowledgePointMapper = knowledgePointMapper;
        this.objectMapper = objectMapper;
    }

    @Tool(name = "query_knowledge_points", description = "查询某个学科下的知识点列表，了解知识点结构。用于生成练习时选择合适的知识点。")
    public String queryKnowledgePoints(
            @ToolParam(description = "学科ID，必填") Long subjectId,
            @ToolParam(description = "按关键词搜索知识点名称，不传则返回全部", required = false) String keyword,
            ToolContext toolContext) {
        String resultJson;
        if (subjectId == null) {
            resultJson = "{\"error\":\"学科ID不能为空\"}";
        } else {
            LambdaQueryWrapper<KnowledgePoint> wrapper = new LambdaQueryWrapper<KnowledgePoint>()
                    .eq(KnowledgePoint::getSubjectId, subjectId)
                    .eq(KnowledgePoint::getEnabled, 1);
            if (StringUtils.hasText(keyword)) {
                wrapper.like(KnowledgePoint::getName, keyword);
            }
            wrapper.orderByAsc(KnowledgePoint::getSortOrder);

            List<KnowledgePoint> points = knowledgePointMapper.selectList(wrapper);
            List<Map<String, Object>> pointList = points.stream()
                    .limit(30)
                    .map(kp -> {
                        Map<String, Object> item = new LinkedHashMap<>();
                        item.put("id", kp.getId());
                        item.put("name", kp.getName());
                        item.put("subjectId", kp.getSubjectId());
                        item.put("description", truncate(kp.getDescription(), 100));
                        return item;
                    })
                    .toList();

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("subjectId", subjectId);
            result.put("totalPoints", points.size());
            result.put("knowledgePoints", pointList);
            resultJson = toJson(result);
        }

        AgentToolSupport.recorder(toolContext).record("query_knowledge_points",
                toJson(Map.of("subjectId", String.valueOf(subjectId), "keyword", String.valueOf(keyword))),
                resultJson);
        return resultJson;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{\"error\":\"序列化失败\"}";
        }
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return null;
        return text.length() <= maxLen ? text : text.substring(0, maxLen) + "...";
    }
}
