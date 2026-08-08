package com.example.aistudyassistant.modules.rag.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 一次检索命中的文档片段，携带引用来源信息（文件名 + 文档ID），
 * 供上层拼接"回答带引用"的提示词或前端渲染引用卡片。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentChunkResult {

    private Long documentId;
    private String fileName;
    private String chunkText;
    private Double score;
}
