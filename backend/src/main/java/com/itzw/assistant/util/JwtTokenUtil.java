package com.itzw.assistant.util;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.itzw.assistant.common.ResultCode;
import com.itzw.assistant.config.JWTConfig;
import com.itzw.assistant.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Getter;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Date;

@Component
public class JwtTokenUtil implements ApplicationContextAware {
    private static final String ISSUER = "mental-health-assistant";

    private static ApplicationContext applicationContext;

    // 用于在静态工具类中获取Spring容器管理的Bean
    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        JwtTokenUtil.applicationContext = applicationContext;
    }

    private static JWTConfig getJWTConfig() {
        return applicationContext.getBean(JWTConfig.class);
    }

    // 生成token的方法
    public static String generateToken(Long userId, String username, Integer roleType) {
        try {
            // 获取jwt的配置
            JWTConfig jwtConfig = getJWTConfig();

            // 生成签名的算法
            Algorithm algorithm = Algorithm.HMAC256(jwtConfig.getSecret());

            // 生成过期时间
            Date expiration = new Date(System.currentTimeMillis() + jwtConfig.getExpiration());

            String token = JWT.create()
                    .withClaim("userId", userId)
                    .withClaim("username", username)
                    .withClaim("roleType", roleType)
                    .withExpiresAt(expiration)
                    .withIssuedAt(new Date())
                    .withIssuer(ISSUER)
                    .sign(algorithm);

            return token;
        } catch (Exception e) {
            throw new RuntimeException("生成token失败" + e);

        }
    }

    // 提取token
    public static String extractTokenFromRequest(HttpServletRequest request) {
        if (request == null) {
            return null;
        }

        String tokenHeader = request.getHeader("token");
        if (StringUtils.hasText(tokenHeader)) {
            return tokenHeader;
        }
        return null;
    }

    // 获取当前token
    public static String getCurrentToken() {
        ServletRequestAttributes attributes =(ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            String token = (String)request.getAttribute("jwtToken");
            if (token != null) {
                return token;
            }

            // 备用方案： 从请求头直接获取
            String headerToken = extractTokenFromRequest(request);
            return headerToken;
        }
        return null;
    }

    // 验证token
    public static TokenVerificationResult validateToken(String token) {
        DecodedJWT jwt = verifyToken(token);
        Long userId = jwt.getClaim("userId").asLong();
        String username= jwt.getClaim("username").asString();

        // 角色类型
        Integer roleType = null;
        try {
            roleType = jwt.getClaim("roleType").asInt();
        } catch (Exception e) {
            String roleTypeStr = jwt.getClaim("roleType").asString();
            if (StringUtils.hasText(roleTypeStr)) {
                roleType= Integer.valueOf(roleTypeStr);
            }
        }

        if (userId != null && StringUtils.hasText(username) && roleType != null) {
            return new TokenVerificationResult(userId,username,roleType,true);
        }
        return null;
    }

    // 验证token有效性
    public static DecodedJWT verifyToken(String token) {
        if (!StringUtils.hasText(token)) {
            throw new JWTVerificationException("Token不能为空");
        }

        // token解码
        JWTConfig jwtConfig = getJWTConfig();
        Algorithm algorithm = Algorithm.HMAC256(jwtConfig.getSecret());
        JWTVerifier verifier = JWT.require(algorithm)
                .withIssuer(ISSUER)
                .build();
        return verifier.verify(token);
    }

    // token验证结果封装类
    @Getter
    public static class TokenVerificationResult {
        private final Long userId;
        private final String username;
        private final Integer roleType;
        private final boolean valid;

        public TokenVerificationResult(Long userId, String username, Integer roleType, boolean valid) {
            this.userId = userId;
            this.username = username;
            this.roleType = roleType;
            this.valid = valid;
        }
    }

    public static Long getCurrentUserId() {
        String token = getCurrentToken();
        if (!StringUtils.hasText(token)) {
            throw new BusinessException(ResultCode.ACCESS_UNAUTHORIZED.getCode(),
                    ResultCode.ACCESS_UNAUTHORIZED.getMsg(), null);
        }
        DecodedJWT jwt;
        try {
            jwt = verifyToken(token);
        } catch (TokenExpiredException e) {
            throw new BusinessException(ResultCode.TOKEN_EXPIRED.getCode(),
                    ResultCode.TOKEN_EXPIRED.getMsg(), null);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.TOKEN_INVALID.getCode(),
                    ResultCode.TOKEN_INVALID.getMsg(), null);
        }
        Long userId = jwt.getClaim("userId").asLong();
        if (userId == null) {
            throw new BusinessException(ResultCode.TOKEN_INVALID.getCode(),
                    ResultCode.TOKEN_INVALID.getMsg(), null);
        }
        return userId;
    }

    /**
     * 从 token 中读取角色类型（1=普通用户，2=管理员）
     */
    public static Integer getCurrentRoleType() {
        String token = getCurrentToken();
        if (!StringUtils.hasText(token)) {
            return null;
        }
        try {
            return verifyToken(token).getClaim("roleType").asInt();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 断言当前登录用户是管理员，否则抛 403
     * 用于后台管理接口，避免普通用户越权读取全站数据
     */
    public static void requireAdmin() {
        // 先确保已登录（未登录会抛 401）
        getCurrentUserId();
        Integer roleType = getCurrentRoleType();
        if (roleType == null || roleType != 2) {
            throw new BusinessException(ResultCode.AUTHORIZED_ERROR.getCode(),
                    ResultCode.AUTHORIZED_ERROR.getMsg(), null);
        }
    }

}
