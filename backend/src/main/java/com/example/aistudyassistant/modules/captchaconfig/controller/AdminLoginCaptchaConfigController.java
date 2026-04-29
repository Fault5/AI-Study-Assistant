package com.example.aistudyassistant.modules.captchaconfig.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.captchaconfig.dto.LoginCaptchaConfigRequest;
import com.example.aistudyassistant.modules.captchaconfig.entity.SysLoginCaptchaConfig;
import com.example.aistudyassistant.modules.captchaconfig.service.LoginCaptchaConfigService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/login-captcha-config")
public class AdminLoginCaptchaConfigController {

    private final LoginCaptchaConfigService captchaConfigService;

    public AdminLoginCaptchaConfigController(LoginCaptchaConfigService captchaConfigService) {
        this.captchaConfigService = captchaConfigService;
    }

    @GetMapping
    public ApiResponse<SysLoginCaptchaConfig> getConfig() {
        return ApiResponse.success(captchaConfigService.getConfig());
    }

    @PutMapping
    public ApiResponse<SysLoginCaptchaConfig> saveConfig(@Valid @RequestBody LoginCaptchaConfigRequest request) {
        return ApiResponse.success(captchaConfigService.saveConfig(request));
    }

    @PostMapping("/test")
    public ApiResponse<String> testConfig(@RequestBody Map<String, String> body) {
        String type = body.getOrDefault("type", "TENCENT");
        if ("TURNSTILE".equals(type)) {
            String turnstileSecretKey = body.get("turnstileSecretKey");
            if (turnstileSecretKey == null || turnstileSecretKey.isBlank()) {
                return ApiResponse.fail(400, "请填写完整的Turnstile配置信息");
            }
            return ApiResponse.success(captchaConfigService.testTurnstileConfig(turnstileSecretKey));
        } else {
            String secretId = body.get("secretId");
            String secretKey = body.get("secretKey");
            String captchaAppId = body.get("captchaAppId");
            String appSecretKey = body.get("appSecretKey");
            if (secretId == null || secretId.isBlank() || secretKey == null || secretKey.isBlank()
                    || captchaAppId == null || captchaAppId.isBlank() || appSecretKey == null || appSecretKey.isBlank()) {
                return ApiResponse.fail(400, "请填写完整的腾讯云配置信息");
            }
            return ApiResponse.success(captchaConfigService.testTencentConfig(secretId, secretKey, captchaAppId, appSecretKey));
        }
    }
}
