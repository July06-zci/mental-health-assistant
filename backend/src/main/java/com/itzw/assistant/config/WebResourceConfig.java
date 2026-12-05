package com.itzw.assistant.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 静态资源映射：/uploads/** -> 统一的文件存储根目录（绝对路径，不依赖工作目录）。
 * 目录位置由 FileStorageConfig 计算，保证"存"和"读"始终指向同一处。
 */
@Configuration
public class WebResourceConfig implements WebMvcConfigurer {

    private final FileStorageConfig fileStorageConfig;

    public WebResourceConfig(FileStorageConfig fileStorageConfig) {
        this.fileStorageConfig = fileStorageConfig;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String uploadDir = fileStorageConfig.getRoot().toUri().toString();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(uploadDir.endsWith("/") ? uploadDir : uploadDir + "/");
    }
}
