package com.example.aistudyassistant.modules.captchaconfig.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginCaptchaConfigRequest {
    @NotBlank(message = "验证模式不能为空")
    private String captchaMode;             // DISABLED / LOCAL / TENCENT / TURNSTILE
    private String secretId;                // 腾讯云账号SecretId (仅TENCENT模式)
    private String secretKey;               // 腾讯云账号SecretKey (仅TENCENT模式)
    private String captchaAppId;            // 验证码应用ID (仅TENCENT模式)
    private String appSecretKey;            // 验证码应用密钥 (仅TENCENT模式)
    private String turnstileSiteKey;        // Cloudflare Turnstile Site Key (仅TURNSTILE模式)
    private String turnstileSecretKey;      // Cloudflare Turnstile Secret Key (仅TURNSTILE模式)
    private Integer enabled;            // 0-关闭 1-启用
}
