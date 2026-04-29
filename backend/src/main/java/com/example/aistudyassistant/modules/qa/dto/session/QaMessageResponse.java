package com.example.aistudyassistant.modules.qa.dto.session;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QaMessageResponse {

    private Long id;
    private Long sessionId;
    private String role;
    private String content;
    private String modelName;
    private Long subjectId;
    private String subjectName;
    private String subjectSource;
    private LocalDateTime createTime;
}
