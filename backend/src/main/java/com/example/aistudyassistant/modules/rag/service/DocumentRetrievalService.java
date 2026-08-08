package com.example.aistudyassistant.modules.rag.service;

import com.example.aistudyassistant.modules.ai.entity.AiModelConfig;
import com.example.aistudyassistant.modules.ai.service.AiConfigService;
import com.example.aistudyassistant.modules.ai.service.AiVectorStoreFactory;
import com.example.aistudyassistant.modules.rag.dto.DocumentChunkResult;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 按用户（可选再按具体文档）检索最相关的文档片段。
 *
 * <p>过滤表达式始终带上 {@code userId}：即使调用方传错 documentId 或压根没传，也不可能检索到
 * 其他用户的文档片段——这与 Agent 工具里"userId 只能来自服务端"的安全原则一致。
 */
@Service
public class DocumentRetrievalService {

    private static final int DEFAULT_TOP_K = 5;
    /**
     * 0~1 的余弦相似度阈值，过低会让不相关片段也被当作"检索到的资料"塞进提示词。
     *
     * <p>用真实 GLM {@code embedding-3} 模型实测过：明显相关的查询/文档对分数在 0.47~0.57 之间，
     * 明显不相关的在 0.13~0.19 之间——中间有很大间隔。0.5 曾经会把刚好落在间隔下沿的相关查询也
     * 过滤掉，0.35 卡在间隔正中间，两侧都留了充足余量。不同 embedding 供应商的相似度数值分布不
     * 一样，如果之后更换供应商，应重新用真实 API 跑一遍相关/不相关查询的分数分布再决定阈值。
     */
    private static final double SIMILARITY_THRESHOLD = 0.35;

    private final AiConfigService aiConfigService;
    private final AiVectorStoreFactory vectorStoreFactory;

    public DocumentRetrievalService(AiConfigService aiConfigService, AiVectorStoreFactory vectorStoreFactory) {
        this.aiConfigService = aiConfigService;
        this.vectorStoreFactory = vectorStoreFactory;
    }

    public List<DocumentChunkResult> search(Long userId, String query, Long documentId, Integer topK) {
        AiModelConfig config = aiConfigService.getEnabledConfig();
        VectorStore vectorStore = vectorStoreFactory.resolve(config);

        String filterExpression = documentId != null
                ? "userId == " + userId + " && documentId == " + documentId
                : "userId == " + userId;

        SearchRequest request = SearchRequest.builder()
                .query(query)
                .topK(topK != null ? topK : DEFAULT_TOP_K)
                .similarityThreshold(SIMILARITY_THRESHOLD)
                .filterExpression(filterExpression)
                .build();

        return vectorStore.similaritySearch(request).stream()
                .map(this::toResult)
                .toList();
    }

    private DocumentChunkResult toResult(Document document) {
        return new DocumentChunkResult(
                toLong(document.getMetadata().get("documentId")),
                String.valueOf(document.getMetadata().get("fileName")),
                document.getText(),
                document.getScore());
    }

    private Long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }
}
