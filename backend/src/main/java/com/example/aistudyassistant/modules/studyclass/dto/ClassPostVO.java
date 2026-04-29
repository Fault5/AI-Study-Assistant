package com.example.aistudyassistant.modules.studyclass.dto;

import lombok.Data;

@Data
public class ClassPostVO {
    private Long id;
    private Long classId;
    private Long userId;
    private String nickname;
    private String title;
    private String content;
    private String createTime;
}
