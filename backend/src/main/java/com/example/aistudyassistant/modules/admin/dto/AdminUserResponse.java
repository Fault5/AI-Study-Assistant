package com.example.aistudyassistant.modules.admin.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminUserResponse {
    private Long id;
    private String username;
    private String nickname;
    private String roleCode;
    private Integer status;
    private LocalDateTime createTime;
}
