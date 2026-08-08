package com.example.aistudyassistant.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Configuration
public class CacheConfig {

    /** 学生仪表盘缓存：按 userId 分组，TTL 5 分钟，最多缓存 1000 个用户 */
    public static final String CACHE_STUDENT_DASHBOARD = "student-dashboard";

    /** 管理员仪表盘缓存：全局单条，TTL 10 分钟 */
    public static final String CACHE_ADMIN_DASHBOARD = "admin-dashboard";

    /** 薄弱点分析缓存：按 userId 分组，TTL 30 分钟，最多缓存 1000 个用户 */
    public static final String CACHE_WEAK_POINT_ANALYSIS = "weak-point-analysis";

    /** 图形验证码缓存：TTL 5 分钟，最多缓存 10000 条 */
    public static final String CACHE_CAPTCHA = "captcha-cache";

    /** 邮箱 OTP 缓存：TTL 5 分钟，最多缓存 10000 条 */
    public static final String CACHE_EMAIL_OTP = "email-otp-cache";

    /** 已轮换作废的 refreshToken 黑名单：TTL 与 refresh token 有效期一致，最多缓存 10000 条 */
    public static final String CACHE_REVOKED_REFRESH_TOKENS = "revoked-refresh-tokens";

    @Bean
    public CacheManager cacheManager(JwtProperties jwtProperties) {
        CaffeineCache studentDashboard = new CaffeineCache(
                CACHE_STUDENT_DASHBOARD,
                Caffeine.newBuilder()
                        .expireAfterWrite(5, TimeUnit.MINUTES)
                        .maximumSize(1000)
                        .build());

        CaffeineCache adminDashboard = new CaffeineCache(
                CACHE_ADMIN_DASHBOARD,
                Caffeine.newBuilder()
                        .expireAfterWrite(10, TimeUnit.MINUTES)
                        .maximumSize(1)
                        .build());

        CaffeineCache weakPointAnalysis = new CaffeineCache(
                CACHE_WEAK_POINT_ANALYSIS,
                Caffeine.newBuilder()
                        .expireAfterWrite(30, TimeUnit.MINUTES)
                        .maximumSize(1000)
                        .build());

        CaffeineCache captchaCache = new CaffeineCache(
                CACHE_CAPTCHA,
                Caffeine.newBuilder()
                        .expireAfterWrite(5, TimeUnit.MINUTES)
                        .maximumSize(10000)
                        .build());

        CaffeineCache emailOtpCache = new CaffeineCache(
                CACHE_EMAIL_OTP,
                Caffeine.newBuilder()
                        .expireAfterWrite(5, TimeUnit.MINUTES)
                        .maximumSize(10000)
                        .build());

        CaffeineCache revokedRefreshTokens = new CaffeineCache(
                CACHE_REVOKED_REFRESH_TOKENS,
                Caffeine.newBuilder()
                        .expireAfterWrite(jwtProperties.getRefreshExpirationSeconds(), TimeUnit.SECONDS)
                        .maximumSize(10000)
                        .build());

        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(studentDashboard, adminDashboard, weakPointAnalysis, captchaCache,
                emailOtpCache, revokedRefreshTokens));
        return manager;
    }
}
