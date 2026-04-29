package com.example.aistudyassistant.modules.studyclass.dto;

import lombok.Data;

@Data
public class ClassVO {
    private Long id;
    private String name;
    private String description;
    private String inviteCode;
    private Long creatorId;
    private String creatorName;
    private Integer memberCount;
    private Integer isOwner;
    private String createdAt;
}
