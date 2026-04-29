package com.example.aistudyassistant.modules.document.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DocumentResponse {
    private Long id;
    private Long subjectId;
    private String subjectName;
    private String fileName;
    private String fileUrl;
    private String summary;
    private String suggestedTopic;
    private LocalDateTime createTime;
    private boolean hasSummary;
}
