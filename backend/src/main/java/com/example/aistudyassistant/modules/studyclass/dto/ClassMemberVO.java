package com.example.aistudyassistant.modules.studyclass.dto;

import lombok.Data;

@Data
public class ClassMemberVO {
    private Long id;
    private Long userId;
    private String nickname;
    private String avatarUrl;
    private String role;
    private String joinedAt;
}
