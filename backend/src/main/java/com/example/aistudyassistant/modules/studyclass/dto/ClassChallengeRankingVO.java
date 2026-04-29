package com.example.aistudyassistant.modules.studyclass.dto;

import lombok.Data;

@Data
public class ClassChallengeRankingVO {
    private Long userId;
    private String nickname;
    private Integer bestScore;
    private Integer submitCount;
}
