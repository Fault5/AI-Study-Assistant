package com.example.aistudyassistant.modules.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("ai_model_config")
public class AiModelConfig {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String provider;
    private String baseUrl;
    private String apiKey;
    private String modelName;
    /** RAG 检索用的 embedding 模型名称；为空表示该配置不支持文档检索 */
    private String embeddingModel;
    /** embedding 模型的 base URL；为空则复用 baseUrl */
    private String embeddingBaseUrl;
    /** embedding 模型的 API Key；为空则复用 apiKey */
    private String embeddingApiKey;
    private BigDecimal temperature;
    private Integer maxTokens;
    private Integer enabled;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
