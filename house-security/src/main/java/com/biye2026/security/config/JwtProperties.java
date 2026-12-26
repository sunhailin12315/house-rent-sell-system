package com.biye2026.security.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 配置（对应论文中 OAuth2/JWT 的落地参数）。
 * secret 必须至少 32 字节（HS256 要求 256 bit）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "house.jwt")
public class JwtProperties {

    /** 签名密钥 */
    private String secret = "house-rebuild-default-jwt-secret-key-2026-must-be-long-enough!!";
    /** 有效期（分钟） */
    private Long expire = 720L;
    /** 请求头名称 */
    private String header = "Authorization";
    /** Token 前缀 */
    private String prefix = "Bearer ";
    /** 签发者 */
    private String issuer = "house";
}