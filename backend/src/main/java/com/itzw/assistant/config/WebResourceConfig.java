package com.itzw.assistant.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * 静态资源映射
 *
 * 上传文件保存在项目根目录 uploads/ 下（见 FileController），
 * 前端用 fileBaseUrl + "uploads/xxx" 拼出 /uploads/xxx 访问。
 * Spring 默认的 spring.web.resources.static-locations=file:uploads/
 * 会把 /ARTICLE/... 映射进 uploads/，与 /uploads/** 对不上，
 * 这里显式注册 /uploads/** -> file:uploads/，保证图片可以直接访问。
 */
@Configuration
public class WebResourceConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String uploadDir = Paths.get("uploads").toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(uploadDir + "/");
    }
}
