package com.example.aistudyassistant.modules.rag.service;

import com.example.aistudyassistant.modules.ai.entity.AiModelConfig;
import com.example.aistudyassistant.modules.ai.service.AiConfigService;
import com.example.aistudyassistant.modules.ai.service.AiVectorStoreFactory;
import com.example.aistudyassistant.modules.document.entity.DocumentRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

/**
 * 文档切分、向量化、入库的管道；替代 {@code DocumentService} 里"摘要截断到 3000 字"的老办法——
 * 现在长文档不再被截断丢弃，而是切成片段分别索引，问答时按需检索最相关的片段。
 */
@Service
public class DocumentIndexingService {

    private static final Logger log = LoggerFactory.getLogger(DocumentIndexingService.class);

    /** 约 500 token 一块；Spring AI 的 TokenTextSplitter 按标点边界切分，不支持重叠窗口。 */
    private static final int CHUNK_SIZE_TOKENS = 500;
    private static final String META_USER_ID = "userId";
    private static final String META_DOCUMENT_ID = "documentId";
    private static final String META_FILE_NAME = "fileName";

    private final AiConfigService aiConfigService;
    private final AiVectorStoreFactory vectorStoreFactory;
    private final TokenTextSplitter textSplitter;

    public DocumentIndexingService(AiConfigService aiConfigService, AiVectorStoreFactory vectorStoreFactory) {
        this.aiConfigService = aiConfigService;
        this.vectorStoreFactory = vectorStoreFactory;
        this.textSplitter = TokenTextSplitter.builder().withChunkSize(CHUNK_SIZE_TOKENS).build();
    }

    /**
     * 索引一篇文档：先清掉该文档已有的旧片段（重新索引场景），再切分入库。
     *
     * @return 实际写入的片段数；文档内容为空时返回 0 且不报错，交由调用方决定如何提示用户
     */
    public int indexDocument(DocumentRecord record) {
        if (!StringUtils.hasText(record.getContentText())) {
            return 0;
        }
        AiModelConfig config = aiConfigService.getEnabledConfig();
        VectorStore vectorStore = vectorStoreFactory.resolve(config);

        deleteChunks(record.getUserId(), record.getId(), vectorStore);

        Document source = new Document(record.getContentText(), Map.of(
                META_USER_ID, record.getUserId(),
                META_DOCUMENT_ID, record.getId(),
                META_FILE_NAME, record.getFileName() == null ? "" : record.getFileName()));
        List<Document> chunks = textSplitter.split(source);
        if (chunks.isEmpty()) {
            return 0;
        }

        vectorStore.add(chunks);
        vectorStoreFactory.persist(config);
        log.info("文档索引完成，documentId={}，chunkCount={}", record.getId(), chunks.size());
        return chunks.size();
    }

    /** 文档被删除时，同步清理其在向量库中的片段，避免检索到已不存在的文档内容。 */
    public void removeDocument(Long userId, Long documentId) {
        AiModelConfig config = aiConfigService.getEnabledConfig();
        VectorStore vectorStore = vectorStoreFactory.resolve(config);
        deleteChunks(userId, documentId, vectorStore);
        vectorStoreFactory.persist(config);
    }

    private void deleteChunks(Long userId, Long documentId, VectorStore vectorStore) {
        FilterExpressionBuilder b = new FilterExpressionBuilder();
        Filter.Expression expression = b.and(
                b.eq(META_USER_ID, userId),
                b.eq(META_DOCUMENT_ID, documentId)).build();
        try {
            vectorStore.delete(expression);
        } catch (Exception e) {
            // 首次索引该文档时向量库里还没有对应片段，delete 命中 0 条属正常情况
            log.debug("清理旧片段时未找到匹配项，documentId={}", documentId, e);
        }
    }
}
