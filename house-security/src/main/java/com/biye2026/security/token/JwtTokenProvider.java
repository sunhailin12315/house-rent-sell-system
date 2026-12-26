package com.biye2026.security.token;

import com.biye2026.security.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 令牌提供者（jjwt 0.12.x API）。
 * 生成 / 解析 / 校验令牌，主题存 username，附加 userId claim。
 */
@Component
public class JwtTokenProvider {

    private final JwtProperties properties;
    private final SecretKey key;

    public JwtTokenProvider(JwtProperties properties) {
        this.properties = properties;
        byte[] secretBytes = properties.getSecret().getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalStateException("house.jwt.secret 至少需要 32 字节（HS256 要求 256 bit）");
        }
        this.key = new SecretKeySpec(secretBytes, "HmacSHA256");
    }

    /** 生成令牌 */
    public String createToken(String username, Long userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + properties.getExpire() * 60_000L);
        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .issuer(properties.getIssuer())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /** 解析令牌（签名/过期校验失败抛异常） */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String getUsername(String token) {
        return parseToken(token).getSubject();
    }

    public Long getUserId(String token) {
        Object value = parseToken(token).get("userId");
        return value == null ? null : Long.valueOf(value.toString());
    }

    public boolean validate(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}