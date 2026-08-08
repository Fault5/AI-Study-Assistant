package com.example.aistudyassistant.modules.auth.service;

import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.config.CacheConfig;
import com.example.aistudyassistant.modules.auth.dto.AuthResponse;
import com.example.aistudyassistant.modules.auth.dto.EmailOtpLoginRequest;
import com.example.aistudyassistant.modules.auth.dto.EmailOtpScene;
import com.example.aistudyassistant.modules.auth.dto.LoginRequest;
import com.example.aistudyassistant.modules.auth.dto.RefreshTokenRequest;
import com.example.aistudyassistant.modules.auth.dto.RegisterRequest;
import com.example.aistudyassistant.modules.auth.util.JwtTokenUtil;
import com.example.aistudyassistant.modules.email.service.EmailService;
import com.example.aistudyassistant.modules.studyrecord.service.StudyRecordService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import com.example.aistudyassistant.modules.user.entity.SysUser;
import com.example.aistudyassistant.modules.user.service.UserService;
import io.jsonwebtoken.Claims;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

@Service
public class AuthService {

    private static final long OTP_RESEND_INTERVAL_MILLIS = 60_000L;

    /** 验证码连续输错达到该次数后作废，防止暴力枚举 */
    private static final int OTP_MAX_VERIFY_ATTEMPTS = 5;

    private final UserService userService;
    private final JwtTokenUtil jwtTokenUtil;
    private final EmailService emailService;
    private final CacheManager cacheManager;
    private final StudyRecordService studyRecordService;

    public AuthService(UserService userService, JwtTokenUtil jwtTokenUtil,
                       EmailService emailService, CacheManager cacheManager,
                       StudyRecordService studyRecordService) {
        this.userService = userService;
        this.jwtTokenUtil = jwtTokenUtil;
        this.emailService = emailService;
        this.cacheManager = cacheManager;
        this.studyRecordService = studyRecordService;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        if (emailService.isEmailVerificationEnabled()) {
            if (!StringUtils.hasText(email)) {
                throw new BusinessException(400, "邮箱验证已启用，请填写邮箱");
            }
            verifyEmailOtp(EmailOtpScene.REGISTER, email, request.getEmailOtp(), true);
        }
        SysUser user = userService.register(request.getUsername(), request.getNickname(), request.getPassword(), email);
        LoginUser loginUser = userService.getLoginUser(user.getId());
        return buildAuthResponse(loginUser);
    }

    public AuthResponse login(LoginRequest request) {
        SysUser user = userService.verifyLogin(request.getUsername(), request.getPassword());
        LoginUser loginUser = userService.getLoginUser(user.getId());
        // 触发每日打卡检查
        studyRecordService.checkIn(user.getId());
        return buildAuthResponse(loginUser);
    }

    public AuthResponse loginByEmailOtp(EmailOtpLoginRequest request) {
        String email = normalizeEmail(request.getEmail());
        verifyEmailOtp(EmailOtpScene.LOGIN, email, request.getEmailOtp(), true);

        SysUser user = userService.getByEmail(email);
        if (user == null) {
            throw new BusinessException(400, "邮箱未绑定账号");
        }
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BusinessException("账号已被禁用");
        }

        // 触发每日打卡检查
        studyRecordService.checkIn(user.getId());

        LoginUser loginUser = userService.getLoginUser(user.getId());
        return buildAuthResponse(loginUser);
    }

    public void resetPasswordByEmailOtp(String email, String emailOtp, String newPassword) {
        String normalizedEmail = normalizeEmail(email);
        verifyEmailOtp(EmailOtpScene.RESET_PASSWORD, normalizedEmail, emailOtp, true);

        SysUser user = userService.getByEmail(normalizedEmail);
        if (user == null) {
            throw new BusinessException(400, "邮箱未绑定账号");
        }
        userService.resetPassword(user.getId(), newPassword);
    }

    public void sendEmailOtp(String email, String sceneValue) {
        EmailOtpScene scene = parseScene(sceneValue);
        String normalizedEmail = normalizeEmail(email);

        if (!emailService.isEmailVerificationEnabled()) {
            throw new BusinessException(400, "邮件验证未启用");
        }

        switch (scene) {
            case REGISTER -> {
                if (userService.existsByEmail(normalizedEmail)) {
                    throw new BusinessException(400, "邮箱已被绑定");
                }
            }
            case LOGIN, RESET_PASSWORD -> {
                if (!userService.existsByEmail(normalizedEmail)) {
                    throw new BusinessException(400, "邮箱未绑定账号");
                }
            }
            default -> throw new BusinessException(400, "不支持的验证码场景");
        }

        Cache otpCache = cacheManager.getCache(CacheConfig.CACHE_EMAIL_OTP);
        checkOtpSendRateLimit(otpCache, scene, normalizedEmail);

        String otp = emailService.generateOtp();
        if (otpCache != null) {
            otpCache.put(buildOtpKey(scene, normalizedEmail), otp);
        }
        try {
            emailService.sendOtp(normalizedEmail, otp, scene);
        } catch (RuntimeException exception) {
            if (otpCache != null) {
                otpCache.evict(buildOtpKey(scene, normalizedEmail));
                otpCache.evict(buildOtpRateLimitKey(scene, normalizedEmail));
            }
            throw exception;
        }
    }

    public AuthResponse refresh(RefreshTokenRequest request) {
        Claims claims;
        try {
            claims = jwtTokenUtil.parseToken(request.getRefreshToken());
        } catch (Exception e) {
            throw new BusinessException(401, "refreshToken 无效或已过期，请重新登录");
        }
        if (!jwtTokenUtil.isRefreshToken(claims)) {
            throw new BusinessException(401, "token 类型错误，请重新登录");
        }
        if (isRevokedRefreshToken(request.getRefreshToken())) {
            // 已轮换作废的 refresh token（重放/泄漏）直接拒绝，要求重新登录
            throw new BusinessException(401, "refreshToken 已失效，请重新登录");
        }
        Long userId = Long.parseLong(claims.getSubject());
        // 校验用户是否存在且状态正常
        SysUser user = userService.getById(userId);
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BusinessException(403, "账号已被禁用");
        }
        // 轮换：新 token 对签发后，旧 refresh token 立即作废
        LoginUser loginUser = userService.getLoginUser(userId);
        AuthResponse response = buildAuthResponse(loginUser);
        revokeRefreshToken(request.getRefreshToken());
        return response;
    }

    private boolean isRevokedRefreshToken(String refreshToken) {
        Cache cache = cacheManager.getCache(CacheConfig.CACHE_REVOKED_REFRESH_TOKENS);
        return cache != null && cache.get(sha256(refreshToken)) != null;
    }

    private void revokeRefreshToken(String refreshToken) {
        Cache cache = cacheManager.getCache(CacheConfig.CACHE_REVOKED_REFRESH_TOKENS);
        if (cache != null) {
            cache.put(sha256(refreshToken), "REVOKED");
        }
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte b : bytes) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (Exception e) {
            // 摘要计算失败属于极端情况，退化为直接存原文（仍能起到作废作用）
            return value;
        }
    }

    private void verifyEmailOtp(EmailOtpScene scene, String email, String emailOtp, boolean evictAfterVerify) {
        if (!StringUtils.hasText(emailOtp)) {
            throw new BusinessException(400, "请填写邮箱验证码");
        }
        Cache otpCache = cacheManager.getCache(CacheConfig.CACHE_EMAIL_OTP);
        String key = buildOtpKey(scene, email);
        String storedOtp = otpCache != null ? otpCache.get(key, String.class) : null;
        if (storedOtp == null || !constantTimeEquals(storedOtp, emailOtp)) {
            if (otpCache != null) {
                int failed = incrementVerifyFailCount(otpCache, scene, email);
                if (failed >= OTP_MAX_VERIFY_ATTEMPTS) {
                    // 连续失败视为爆破尝试：作废验证码并要求重新获取
                    otpCache.evict(key);
                    throw new BusinessException(429, "验证码已失效，请重新获取");
                }
            }
            throw new BusinessException(400, "邮箱验证码错误或已过期");
        }
        if (otpCache != null) {
            otpCache.evict(buildVerifyFailKey(scene, email));
            if (evictAfterVerify) {
                otpCache.evict(key);
            }
        }
    }

    private int incrementVerifyFailCount(Cache otpCache, EmailOtpScene scene, String email) {
        String failKey = buildVerifyFailKey(scene, email);
        Integer current = otpCache.get(failKey, Integer.class);
        int next = (current == null ? 0 : current) + 1;
        otpCache.put(failKey, next);
        return next;
    }

    private String buildOtpKey(EmailOtpScene scene, String email) {
        return scene.name() + ":" + email;
    }

    private String buildOtpRateLimitKey(EmailOtpScene scene, String email) {
        return "RATE_LIMIT:" + scene.name() + ":" + email;
    }

    private String buildVerifyFailKey(EmailOtpScene scene, String email) {
        return "FAIL_COUNT:" + scene.name() + ":" + email;
    }

    private void checkOtpSendRateLimit(Cache otpCache, EmailOtpScene scene, String email) {
        if (otpCache == null) {
            return;
        }
        String rateLimitKey = buildOtpRateLimitKey(scene, email);
        Long lastSentAt = otpCache.get(rateLimitKey, Long.class);
        long now = System.currentTimeMillis();
        if (lastSentAt != null) {
            long elapsed = now - lastSentAt;
            if (elapsed < OTP_RESEND_INTERVAL_MILLIS) {
                long waitSeconds = (OTP_RESEND_INTERVAL_MILLIS - elapsed + 999) / 1000;
                throw new BusinessException(429, "请求过于频繁，请在" + waitSeconds + "秒后重试");
            }
        }
        otpCache.put(rateLimitKey, now);
    }

    private EmailOtpScene parseScene(String sceneValue) {
        if (!StringUtils.hasText(sceneValue)) {
            throw new BusinessException(400, "验证码场景不能为空");
        }
        try {
            return EmailOtpScene.valueOf(sceneValue.trim().toUpperCase());
        } catch (Exception ex) {
            throw new BusinessException(400, "不支持的验证码场景");
        }
    }

    private String normalizeEmail(String email) {
        if (!StringUtils.hasText(email)) {
            return null;
        }
        return email.trim().toLowerCase();
    }

    /**
     * 常量时间字符串比较，防止时序侧信道攻击
     */
    private boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8));
    }

    private AuthResponse buildAuthResponse(LoginUser loginUser) {
        String token = jwtTokenUtil.generateToken(loginUser.getUserId(), loginUser.getRoleCode());
        String refreshToken = jwtTokenUtil.generateRefreshToken(loginUser.getUserId(), loginUser.getRoleCode());
        return new AuthResponse(token, refreshToken,
                loginUser.getUsername(), loginUser.getNickname(),
                loginUser.getAvatarUrl(), loginUser.getRoleCode());
    }
}
