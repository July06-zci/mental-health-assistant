package com.itzw.assistant.config;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * JWT 配置（jwt.* 前缀）
 *
 * 安全约定：
 *  - 生产部署必须通过环境变量 JWT_SECRET 注入固定的密钥（至少 32 字符随机串），
 *    否则每次重启都会生成新的随机密钥，导致所有已登录用户的 token 失效（需重新登录）。
 *  - 绝不允许把真实密钥写死在代码或配置文件里提交到仓库。
 */
@Slf4j
@Component
@Data
@ConfigurationProperties(prefix = "jwt")
public class JWTConfig {
    private String secret;
    private long expiration;
    private long refreshExpiration;
    private String header;
    private String tokenPrefix;

    @PostConstruct
    public void initSecret() {
        if (secret == null || secret.isBlank()) {
            byte[] bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            secret = HexFormat.of().formatHex(bytes);
            log.warn("未配置 JWT_SECRET 环境变量，已生成本次运行用的随机密钥；重启后所有登录态将失效，生产环境请务必显式配置！");
        } else if (secret.length() < 32) {
            log.warn("JWT_SECRET 长度不足 32 字符，签名强度偏弱，建议更换为更长的随机密钥");
        }
    }
}
