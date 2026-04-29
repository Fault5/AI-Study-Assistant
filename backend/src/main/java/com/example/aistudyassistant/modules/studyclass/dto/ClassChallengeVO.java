package com.example.aistudyassistant.modules.studyclass.dto;

import lombok.Data;

@Data
public class ClassChallengeVO {
    private Long id;
    private Long classId;
    private Long creatorId;
    private String creatorName;
    private String title;
    private String description;
    private String deadline;
    private Integer status;
    private Integer bestScore;
    private String myComment;
}
