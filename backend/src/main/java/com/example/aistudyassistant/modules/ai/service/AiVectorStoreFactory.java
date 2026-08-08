package com.example.aistudyassistant.modules.ai.service;

import com.example.aistudyassistant.modules.ai.entity.AiModelConfig;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 按当前启用的 embedding 配置解析（并持久化）RAG 用的 {@link VectorStore}。
 *
 * <p>{@link SimpleVectorStore} 是纯内存实现，不重启也不会自动落盘，因此这里显式管理它与本地
 * JSON 文件之间的映射：首次解析时若文件已存在就 {@code load()} 恢复历史索引，每次写入
 * （{@link #persist}）后落盘，应用重启或管理员调整聊天参数（不影响 embedding 指纹）都不会
 * 丢失已索引的文档。
 *
 * <p>向量库文件按 embedding 指纹（baseUrl+apiKey+embeddingModel）区分：一旦管理员切换了
 * embedding 供应商或模型，旧向量与新模型不在同一向量空间、无法比较，因此这里改用另一个文件，
 * 而不是把不兼容的向量混进同一个索引——原有文档需要重新索引，这是切换 embedding 模型时
 * 无法回避的代价，不是本实现的缺陷。
 */
@Component
public class AiVectorStoreFactory {

    private static final Logger log = LoggerFactory.getLogger(AiVectorStoreFactory.class);

    private final AiEmbeddingModelFactory embeddingModelFactory;
    private final File vectorStoreDir;
    private final Cache<String, SimpleVectorStore> storeCache = Caffeine.newBuilder()
            .maximumSize(4)
            .build();

    public AiVectorStoreFactory(AiEmbeddingModelFactory embeddingModelFactory,
                                @Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.embeddingModelFactory = embeddingModelFactory;
        this.vectorStoreDir = new File(uploadDir, "vector-store");
    }

    public VectorStore resolve(AiModelConfig config) {
        String fingerprint = embeddingModelFactory.embeddingFingerprint(config);
        return storeCache.get(fingerprint, key -> build(config, fingerprint));
    }

    /**
     * 将当前指纹对应的向量库落盘。写入/删除文档后必须调用，否则重启后索引会丢失。
     */
    public void persist(AiModelConfig config) {
        String fingerprint = embeddingModelFactory.embeddingFingerprint(config);
        SimpleVectorStore store = storeCache.getIfPresent(fingerprint);
        if (store == null) {
            return;
        }
        store.save(fileFor(fingerprint));
    }

    private SimpleVectorStore build(AiModelConfig config, String fingerprint) {
        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModelFactory.resolve(config)).build();
        File file = fileFor(fingerprint);
        if (file.exists()) {
            try {
                store.load(file);
            } catch (Exception e) {
                log.warn("加载本地向量库文件失败，将从空索引开始，file={}", file, e);
            }
        }
        return store;
    }

    private File fileFor(String fingerprint) {
        if (!vectorStoreDir.exists()) {
            vectorStoreDir.mkdirs();
        }
        return new File(vectorStoreDir, "vs-" + sha256(fingerprint) + ".json");
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }
}
