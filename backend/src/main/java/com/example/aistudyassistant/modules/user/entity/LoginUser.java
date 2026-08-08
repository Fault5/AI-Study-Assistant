package com.example.aistudyassistant.modules.user.entity;

import lombok.Data;

@Data
public class LoginUser {

    private Long userId;
    private String username;
    private String nickname;
    private String avatarUrl;
    private String roleCode;
    private String email;
    private String phone;
}
