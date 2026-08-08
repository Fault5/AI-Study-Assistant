package com.example.aistudyassistant.modules.agent.tool;

import com.example.aistudyassistant.modules.ai.service.AiClientService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class QaAnswerTool implements AgentToolBean {

    private final AiClientService aiClientService;
    private final ObjectMapper objectMapper;

    public QaAnswerTool(AiClientService aiClientService, ObjectMapper objectMapper) {
        this.aiClientService = aiClientService;
        this.objectMapper = objectMapper;
    }

    @Tool(name = "answer_question", description = "回答用户的学习问题。当用户直接提问知识点、概念、解题方法等学术问题时调用。")
    public String answerQuestion(
            @ToolParam(description = "用户的问题") String question,
            @ToolParam(description = "学科名称，有助于更精准回答，不确定可不传", required = false) String subjectName,
            ToolContext toolContext) {
        String resultJson;
        if (!StringUtils.hasText(question)) {
            resultJson = "{\"error\":\"问题不能为空\"}";
        } else {
            String prompt = StringUtils.hasText(subjectName) ? "【学科：" + subjectName + "】" + question : question;
            try {
                String answer = aiClientService.chat(prompt);
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("question", question);
                result.put("answer", answer);
                result.put("subjectName", subjectName);
                resultJson = toJson(result);
            } catch (Exception e) {
                resultJson = "{\"error\":\"问答失败: " + escapeJson(e.getMessage()) + "\"}";
            }
        }

        AgentToolSupport.recorder(toolContext).record("answer_question",
                toJson(Map.of("question", String.valueOf(question), "subjectName", String.valueOf(subjectName))),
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

    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
