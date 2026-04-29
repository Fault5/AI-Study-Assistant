package com.example.aistudyassistant.modules.auth.util;

import com.example.aistudyassistant.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtTokenUtil {

    private static final String TOKEN_TYPE_ACCESS  = "access";
    private static final String TOKEN_TYPE_REFRESH = "refresh";

    private final JwtProperties jwtProperties;

    public JwtTokenUtil(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    /** 生成短期访问 token（默认 2 小时） */
    public String generateToken(Long userId, String roleCode) {
        return buildToken(userId, roleCode, TOKEN_TYPE_ACCESS, jwtProperties.getExpirationSeconds());
    }

    /** 生成长期刷新 token（默认 7 天） */
    public String generateRefreshToken(Long userId, String roleCode) {
        return buildToken(userId, roleCode, TOKEN_TYPE_REFRESH, jwtProperties.getRefreshExpirationSeconds());
    }

    /** 解析 token，返回 Claims（过期或签名错误时抛出异常） */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSecretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** 校验是否为刷新 token */
    public boolean isRefreshToken(Claims claims) {
        return TOKEN_TYPE_REFRESH.equals(claims.get("type", String.class));
    }

    /** 校验是否为访问 token */
    public boolean isAccessToken(Claims claims) {
        return TOKEN_TYPE_ACCESS.equals(claims.get("type", String.class));
    }

    private String buildToken(Long userId, String roleCode, String type, long expirationSeconds) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationSeconds * 1000);
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", roleCode)
                .claim("type", type)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getSecretKey())
                .compact();
    }

    private SecretKey getSecretKey() {
        return Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }
}
