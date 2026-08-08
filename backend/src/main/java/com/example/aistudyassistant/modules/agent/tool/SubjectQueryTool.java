package com.example.aistudyassistant.modules.agent.tool;

import com.example.aistudyassistant.modules.subject.entity.Subject;
import com.example.aistudyassistant.modules.subject.service.SubjectService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class SubjectQueryTool implements AgentToolBean {

    private final SubjectService subjectService;
    private final ObjectMapper objectMapper;

    public SubjectQueryTool(SubjectService subjectService, ObjectMapper objectMapper) {
        this.subjectService = subjectService;
        this.objectMapper = objectMapper;
    }

    @Tool(name = "query_subjects", description = "查询所有可用学科列表。用于了解用户可以选择哪些学科进行学习和练习，或在生成练习前把学科名转成学科ID。")
    public String querySubjects(ToolContext toolContext) {
        List<Subject> subjects = subjectService.listEnabled();

        List<Map<String, Object>> subjectList = subjects.stream()
                .map(s -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", s.getId());
                    item.put("name", s.getName());
                    item.put("description", s.getDescription());
                    return item;
                })
                .toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalSubjects", subjects.size());
        result.put("subjects", subjectList);

        String resultJson = toJson(result);
        AgentToolSupport.recorder(toolContext).record("query_subjects", "{}", resultJson);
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
