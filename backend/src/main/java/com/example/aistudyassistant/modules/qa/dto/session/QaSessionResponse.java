package com.example.aistudyassistant.modules.qa.dto.session;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QaSessionResponse {

    private Long id;
    private Long subjectId;
    private String subjectName;
    private String subjectSource;
    private String title;
    private LocalDateTime lastMessageAt;
    private LocalDateTime createTime;
}
