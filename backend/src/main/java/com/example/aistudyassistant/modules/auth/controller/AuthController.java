package com.example.aistudyassistant.modules.auth.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.config.CacheConfig;
import com.example.aistudyassistant.modules.auth.dto.AuthResponse;
import com.example.aistudyassistant.modules.auth.dto.CaptchaResponse;
import com.example.aistudyassistant.modules.auth.dto.EmailOtpLoginRequest;
import com.example.aistudyassistant.modules.auth.dto.LoginRequest;
import com.example.aistudyassistant.modules.auth.dto.RefreshTokenRequest;
import com.example.aistudyassistant.modules.auth.dto.RegisterRequest;
import com.example.aistudyassistant.modules.auth.dto.ResetPasswordByEmailOtpRequest;
import com.example.aistudyassistant.modules.auth.dto.SendOtpRequest;
import com.example.aistudyassistant.modules.auth.service.AuthService;
import com.example.aistudyassistant.modules.email.service.EmailService;
import com.example.aistudyassistant.common.util.IpUtil;
import com.example.aistudyassistant.modules.captchaconfig.service.LoginCaptchaConfigService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.cache.CacheManager;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CacheManager cacheManager;
    private final EmailService emailService;
    private final LoginCaptchaConfigService loginCaptchaConfigService;

    public AuthController(AuthService authService, CacheManager cacheManager, EmailService emailService, LoginCaptchaConfigService loginCaptchaConfigService) {
        this.authService = authService;
        this.cacheManager = cacheManager;
        this.emailService = emailService;
        this.loginCaptchaConfigService = loginCaptchaConfigService;
    }

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        if (!emailService.isEmailVerificationEnabled()) {
            String storedCode = lookupCaptcha(request.getCaptchaId());
            if (storedCode == null || !constantTimeEqualsIgnoreCase(storedCode, request.getCaptchaCode())) {
                return ApiResponse.fail(400, "图形验证码错误或已过期");
            }
            evictCaptcha(request.getCaptchaId());
        }
        return ApiResponse.success(authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String mode = loginCaptchaConfigService.getCaptchaMode();
        if ("LOCAL".equals(mode)) {
            String storedCode = lookupCaptcha(request.getCaptchaId());
            if (storedCode == null || !constantTimeEqualsIgnoreCase(storedCode, request.getCaptchaCode())) {
                return ApiResponse.fail(400, "图形验证码错误或已过期");
            }
            evictCaptcha(request.getCaptchaId());
        } else if ("TENCENT".equals(mode)) {
            if (request.getTencentTicket() == null || request.getTencentTicket().isBlank()) {
                return ApiResponse.fail(400, "请完成验证码验证");
            }
            String userIp = IpUtil.getClientIp(httpRequest);
            loginCaptchaConfigService.verifyTencentCaptcha(request.getTencentTicket(), request.getTencentRandstr(), userIp);
        } else if ("TURNSTILE".equals(mode)) {
            if (request.getTurnstileToken() == null || request.getTurnstileToken().isBlank()) {
                return ApiResponse.fail(400, "请完成验证码验证");
            }
            String userIp = IpUtil.getClientIp(httpRequest);
            loginCaptchaConfigService.verifyTurnstileCaptcha(request.getTurnstileToken(), userIp);
        }
        return ApiResponse.success(authService.login(request));
    }

    @PostMapping("/login-by-email-otp")
    public ApiResponse<AuthResponse> loginByEmailOtp(@Valid @RequestBody EmailOtpLoginRequest request) {
        return ApiResponse.success(authService.loginByEmailOtp(request));
    }

    @PostMapping("/reset-password-by-email-otp")
    public ApiResponse<String> resetPasswordByEmailOtp(@Valid @RequestBody ResetPasswordByEmailOtpRequest request) {
        authService.resetPasswordByEmailOtp(request.getEmail(), request.getEmailOtp(), request.getNewPassword());
        return ApiResponse.success("密码重置成功");
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.success(authService.refresh(request));
    }

    @GetMapping("/email-verification-status")
    public ApiResponse<Boolean> emailVerificationStatus() {
        return ApiResponse.success(emailService.isEmailVerificationEnabled());
    }

    @GetMapping("/login-captcha-status")
    public ApiResponse<java.util.Map<String, Object>> loginCaptchaStatus() {
        String mode = loginCaptchaConfigService.getCaptchaMode();
        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("mode", mode);
        if ("TENCENT".equals(mode)) {
            com.example.aistudyassistant.modules.captchaconfig.entity.SysLoginCaptchaConfig config = loginCaptchaConfigService.getConfig();
            if (config != null && config.getCaptchaAppId() != null) {
                result.put("captchaAppId", config.getCaptchaAppId());
            }
        } else if ("TURNSTILE".equals(mode)) {
            com.example.aistudyassistant.modules.captchaconfig.entity.SysLoginCaptchaConfig config = loginCaptchaConfigService.getConfig();
            if (config != null && config.getTurnstileSiteKey() != null) {
                result.put("turnstileSiteKey", config.getTurnstileSiteKey());
            }
        }
        return ApiResponse.success(result);
    }

    @GetMapping("/captcha")
    public ApiResponse<CaptchaResponse> captcha() {
        cn.hutool.captcha.LineCaptcha captchaGen = cn.hutool.captcha.CaptchaUtil.createLineCaptcha(120, 40, 4, 5);
        String captchaId = java.util.UUID.randomUUID().toString().replace("-", "");
        String code = captchaGen.getCode();
        org.springframework.cache.Cache cache = cacheManager.getCache(CacheConfig.CACHE_CAPTCHA);
        if (cache != null) {
            cache.put(captchaId, code);
        }
        String imageBase64 = "data:image/png;base64," + captchaGen.getImageBase64();
        return ApiResponse.success(new CaptchaResponse(captchaId, imageBase64));
    }

    @PostMapping("/send-email-otp")
    public ApiResponse<String> sendEmailOtp(@Valid @RequestBody SendOtpRequest request) {
        String storedCode = lookupCaptcha(request.getCaptchaId());
        if (storedCode == null || !constantTimeEqualsIgnoreCase(storedCode, request.getCaptchaCode())) {
            return ApiResponse.fail(400, "图形验证码错误或已过期");
        }
        evictCaptcha(request.getCaptchaId());

        authService.sendEmailOtp(request.getEmail(), request.getScene());
        return ApiResponse.success("验证码已发送");
    }

    private String lookupCaptcha(String captchaId) {
        if (captchaId == null || captchaId.isBlank()) {
            return null;
        }
        org.springframework.cache.Cache captchaCache = cacheManager.getCache(CacheConfig.CACHE_CAPTCHA);
        return captchaCache != null ? captchaCache.get(captchaId, String.class) : null;
    }

    private void evictCaptcha(String captchaId) {
        if (captchaId == null) {
            return;
        }
        org.springframework.cache.Cache captchaCache = cacheManager.getCache(CacheConfig.CACHE_CAPTCHA);
        if (captchaCache != null) {
            captchaCache.evict(captchaId);
        }
    }

    /**
     * 常量时间字符串比较（忽略大小写），防止时序侧信道攻击
     */
    private boolean constantTimeEqualsIgnoreCase(String a, String b) {
        if (a == null || b == null) return a == b;
        return MessageDigest.isEqual(
                a.toLowerCase(java.util.Locale.ROOT).getBytes(StandardCharsets.UTF_8),
                b.toLowerCase(java.util.Locale.ROOT).getBytes(StandardCharsets.UTF_8));
    }
}
