package com.example.aistudyassistant.modules.email.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.email.entity.SysEmailConfig;
import com.example.aistudyassistant.modules.email.service.EmailService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/email-config")
public class AdminEmailConfigController {

    private final EmailService emailService;

    public AdminEmailConfigController(EmailService emailService) {
        this.emailService = emailService;
    }

    @GetMapping
    public ApiResponse<SysEmailConfig> getConfig() {
        return ApiResponse.success(emailService.getConfig());
    }

    @PutMapping
    public ApiResponse<SysEmailConfig> saveConfig(@RequestBody SysEmailConfig config) {
        return ApiResponse.success(emailService.saveConfig(config));
    }

    @PostMapping("/test")
    public ApiResponse<String> testEmail(@RequestBody Map<String, Object> body) {
        String toEmail = (String) body.get("email");
        if (toEmail == null || toEmail.isEmpty()) {
            return ApiResponse.fail(400, "请提供测试邮箱地址");
        }
        SysEmailConfig config = new SysEmailConfig();
        config.setSmtpHost((String) body.get("smtpHost"));
        Object port = body.get("smtpPort");
        config.setSmtpPort(port != null ? ((Number) port).intValue() : 587);
        config.setUsername((String) body.get("username"));
        config.setPassword((String) body.get("password"));
        config.setFromName((String) body.getOrDefault("fromName", "AI学习助手"));
        emailService.sendTestEmailDirect(config, toEmail);
        return ApiResponse.success("测试邮件发送成功");
    }

    @PostMapping("/enable")
    public ApiResponse<SysEmailConfig> enable(@RequestBody Map<String, Integer> body) {
        SysEmailConfig config = emailService.getConfig();
        if (config == null) {
            return ApiResponse.fail(400, "请先配置邮件设置");
        }
        config.setEnabled(body.getOrDefault("enabled", 0));
        emailService.saveConfig(config);
        return ApiResponse.success(config);
    }
}
