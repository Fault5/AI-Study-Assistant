package com.example.aistudyassistant.modules.agent.tool;

import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.rag.dto.DocumentChunkResult;
import com.example.aistudyassistant.modules.rag.service.DocumentRetrievalService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

/**
 * 让 Agent 能够检索用户自己上传过的学习文档，而不仅是查询已结构化的错题、练习、学习记录等数据。
 * 是 RAG 管道（{@link DocumentRetrievalService}）在 Agent 架构里的落地点。
 */
@Component
public class DocumentSearchTool implements AgentToolBean {

    private final DocumentRetrievalService documentRetrievalService;
    private final ObjectMapper objectMapper;

    public DocumentSearchTool(DocumentRetrievalService documentRetrievalService, ObjectMapper objectMapper) {
        this.documentRetrievalService = documentRetrievalService;
        this.objectMapper = objectMapper;
    }

    @Tool(name = "search_documents", description = "在用户上传过的学习文档中检索与问题相关的内容片段，并返回来源文件名。"
            + "当用户的问题可能来自自己上传的资料、或用户明确要求“根据我上传的文档”回答时调用。"
            + "如果检索结果为空或提示未配置检索能力，就说明当前无法基于文档回答，应转而用其他方式（如 answer_question）处理，不要编造文档内容。")
    public String searchDocuments(
            @ToolParam(description = "检索的问题或关键词") String query,
            @ToolParam(description = "限定只在某一篇文档中检索，不传则搜索该用户全部已上传文档", required = false) Long documentId,
            ToolContext toolContext) {
        Long userId = AgentToolSupport.currentUserId(toolContext);
        String resultJson;
        if (!StringUtils.hasText(query)) {
            resultJson = "{\"error\":\"检索问题不能为空\"}";
        } else {
            try {
                List<DocumentChunkResult> chunks = documentRetrievalService.search(userId, query, documentId, 5);
                resultJson = toJson(Map.of("chunkCount", chunks.size(), "chunks", chunks));
            } catch (BusinessException e) {
                resultJson = toJson(Map.of("error", e.getMessage()));
            } catch (Exception e) {
                resultJson = "{\"error\":\"文档检索失败，请稍后重试\"}";
            }
        }

        AgentToolSupport.recorder(toolContext).record("search_documents",
                toJson(Map.of("query", String.valueOf(query), "documentId", String.valueOf(documentId))),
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
}
