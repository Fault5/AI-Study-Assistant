package com.example.aistudyassistant.modules.captchaconfig.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_login_captcha_config")
public class SysLoginCaptchaConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String captchaMode;        // DISABLED / LOCAL / TENCENT / TURNSTILE
    private String secretId;           // 腾讯云账号SecretId (仅TENCENT模式)
    private String secretKey;          // 腾讯云账号SecretKey (仅TENCENT模式)
    private String captchaAppId;       // 验证码应用ID (仅TENCENT模式)
    private String appSecretKey;       // 验证码应用密钥 (仅TENCENT模式)
    private String turnstileSiteKey;   // Cloudflare Turnstile Site Key (仅TURNSTILE模式)
    private String turnstileSecretKey; // Cloudflare Turnstile Secret Key (仅TURNSTILE模式)
    private Integer enabled;      // 0-关闭 1-启用
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
