package com.itzw.assistant.util;

import com.itzw.assistant.DTO.response.UserLoginResponseDTO;
import com.itzw.assistant.common.ResultCode;
import com.itzw.assistant.config.SecurityConfig;
import com.itzw.assistant.enumClass.UserStatus;
import com.itzw.assistant.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

public class JwtAuthenticationFilter extends OncePerRequestFilter {
    @Resource
    private UserService userService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return SecurityConfig.isPublicPATH(request.getRequestURI(), request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        try {
            doAuthenticate(request, response, chain);
        } catch (com.auth0.jwt.exceptions.JWTVerificationException e) {
            clearSecurityContext();
            ResponseUtil.writeError(response, ResultCode.TOKEN_INVALID);
        } catch (Exception e) {
            // 过滤器内的异常不能抛回给容器，否则会变成默认错误页（前端拿不到统一 Result）
            clearSecurityContext();
            if (!response.isCommitted()) {
                ResponseUtil.writeError(response, ResultCode.TOKEN_INVALID);
            }
        }
    }

    private void doAuthenticate(HttpServletRequest request,
                                HttpServletResponse response,
                                FilterChain chain) throws ServletException, IOException {

        // 获取请求的URI和方法
        String requestUri = request.getRequestURI();
        String method = request.getMethod();

        // 1.提取 JWT token
        String token = JwtTokenUtil.extractTokenFromRequest(request);
        if (StringUtils.hasText(token)) {
            // 2.验证token并获取用户信息
            JwtTokenUtil.TokenVerificationResult validationResult = JwtTokenUtil.validateToken(token);
            if (validationResult != null && validationResult.isValid()) {
                // 3.查询用户信息验证用户的状态
                UserLoginResponseDTO.UserDetailResponseDTO user = userService.getUserById(validationResult.getUserId());
                if (user != null && UserStatus.NORMAL.getCode().equals(user.getStatus())) {
                    // 4. 创建Spring Security认证对象（角色名规范化：2=管理员 ROLE_ADMIN，1=普通用户 ROLE_USER）
                    String role = Integer.valueOf(2).equals(validationResult.getRoleType()) ? "ADMIN" : "USER";
                    List<SimpleGrantedAuthority> authorities= Collections.singletonList(
                            new SimpleGrantedAuthority("ROLE_" + role)
                    );

                    // 创建UsernamePasswordAuthenticationToken对象
                    UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                            validationResult.getUsername(),// 用户名作主体
                            null,
                            authorities
                    );

                    // 设置认证信息到Spring Security上下文
                    SecurityContextHolder.getContext().setAuthentication(authentication);

                    // 将token存储到请求属性中
                    request.setAttribute("jwtToken", token);
                } else {
                    clearSecurityContext();
                    ResponseUtil.writeError(response, ResultCode.TOKEN_ACCESS_FORBIDDEN);
                    return;
                }
            } else {
                clearSecurityContext();
                ResponseUtil.writeError(response,ResultCode.TOKEN_INVALID);
                return;
            }

        } else {
            // 清理上下文
            clearSecurityContext();
            ResponseUtil.writeError(response, ResultCode.ACCESS_UNAUTHORIZED);
            return;
        }

        // 继续过滤器链
        chain.doFilter(request,response);
    }

    // 清理Spring Security上下文
    private void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }
}
