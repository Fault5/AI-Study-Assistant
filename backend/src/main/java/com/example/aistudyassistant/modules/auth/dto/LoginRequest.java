package com.example.aistudyassistant.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;

    /** 本地图形验证码ID (LOCAL模式) */
    private String captchaId;

    /** 本地图形验证码 (LOCAL模式) */
    private String captchaCode;

    /** 腾讯云验证票据 (TENCENT模式) */
    private String tencentTicket;

    /** 腾讯云验证随机串 (TENCENT模式) */
    private String tencentRandstr;

    /** Cloudflare Turnstile 验证令牌 (TURNSTILE模式) */
    private String turnstileToken;
}
