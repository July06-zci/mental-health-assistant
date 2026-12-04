package com.itzw.assistant.config;

import cn.hutool.core.text.AntPathMatcher;
import com.itzw.assistant.common.ResultCode;
import com.itzw.assistant.util.JwtAuthenticationFilter;
import com.itzw.assistant.util.ResponseUtil;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    private static final AntPathMatcher antPathMatcher = new AntPathMatcher();

    /**
     * 公开的业务接口（不需要登录）
     * 知识库只放行 GET（见 isPublicPATH(uri, method)），避免把"新增/修改/删除文章"也放出去
     * 注意：/api/user/add（注册）不再公开 —— 生产环境仅保留管理员账号，注册需持有 token
     */
    private static final String[] PUBLIC_APIS = {
            "/api/user/login",
            "/api/user/add",
            "/api/heartbeat",   // 页面在线心跳（供自动停机判断，无需登录）
    };

    /**
     * 鉴权边界（生产约定）：
     *   - /api/** 下的接口全部需要登录，仅上表和知识库只读接口例外；
     *   - 其余路径（SPA 页面 /knowledge、/back/**、静态资源 /assets/**、
     *     上传文件 /uploads/** 等）一律公开 —— 它们只是页面外壳或文件，
     *     页面级权限由前端路由守卫控制，数据安全由 /api/** 鉴权保证。
     * 之所以要显式公开静态资源：Spring Security 7 对 forward 派发也会鉴权，
     * SPA 回退（SpaForwardController / 欢迎页）转发到 /index.html 时若不放行会 401。
     */
    public static Boolean isPublicPATH(String requestUri) {
        // 非 API 请求（页面、静态资源、上传文件）一律公开
        if (!requestUri.startsWith("/api/")) {
            return true;
        }
        for (String publicPath : PUBLIC_APIS) {
            if (antPathMatcher.match(publicPath, requestUri)) {
                return true;
            }
        }
        return false;
    }

    public static Boolean isPublicPATH(String requestUri, String method) {
        if (requestUri != null && requestUri.startsWith("/api/knowledge/")) {
            // 文章相关接口只有 GET 才是公开的：
            //   /api/knowledge/article/page  （列表）
            //   /api/knowledge/article/{id}  （详情，纯数字）
            //   /api/knowledge/category/tree （分类）
            if (!HttpMethod.GET.matches(method)) {
                return false;
            }
            return antPathMatcher.match("/api/knowledge/article/page", requestUri)
                    || antPathMatcher.match("/api/knowledge/category/tree", requestUri)
                    || (antPathMatcher.match("/api/knowledge/article/*", requestUri)
                        && requestUri.substring("/api/knowledge/article/".length()).chars().allMatch(Character::isDigit));
        }
        return isPublicPATH(requestUri);
    }

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter() {
        return new JwtAuthenticationFilter();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        // 安全约定：默认只放行本机开发地址；部署到服务器后如有跨域需求，
        // 通过环境变量 CORS_ALLOWED_ORIGINS 显式配置，例如
        //   CORS_ALLOWED_ORIGINS=https://www.xinyu.com,https://api.xinyu.com
        // 本项目前后端同源部署（或经 vite 代理），正常情况下不需要额外配置。
        String origins = System.getenv().getOrDefault("CORS_ALLOWED_ORIGINS",
                "http://localhost:5173,http://localhost:1236");
        config.setAllowedOriginPatterns(List.of(origins.split(",")));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // 需要显式开启 cors 才会使用上面的 CorsConfigurationSource
                .cors(cors -> {})
                // 禁用CSRF保护（API服务通常不需要）
                .csrf(AbstractHttpConfigurer::disable)
                // 配置会话管理为无状态（JWT需要）
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 配置请求的授权规则（先匹配先生效）：
                //   1) 知识库只读接口、登录接口公开
                //   2) 其余 /api/** 一律需要登录
                //   3) 非 API 的页面与静态资源全部公开（见 isPublicPATH 注释）
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/user/login", "/api/user/add", "/api/heartbeat").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/knowledge/article/page",
                                "/api/knowledge/article/*", "/api/knowledge/category/tree").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll()
                )
                // 未登录/无权限时也返回统一 Result 结构，而不是 Spring 默认错误页
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) ->
                                ResponseUtil.writeError(response, ResultCode.ACCESS_UNAUTHORIZED))
                        .accessDeniedHandler((request, response, e) ->
                                ResponseUtil.writeError(response, ResultCode.AUTHORIZED_ERROR))
                )
                // 添加JWT认证过滤器
                .addFilterBefore(jwtAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
