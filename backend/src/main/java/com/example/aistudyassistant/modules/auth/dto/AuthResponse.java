package com.example.aistudyassistant.modules.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AuthResponse {

    private String token;
    private String refreshToken;
    private String username;
    private String nickname;
    private String avatarUrl;
    private String roleCode;
}
