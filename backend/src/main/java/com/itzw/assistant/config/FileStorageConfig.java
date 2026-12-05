package com.itzw.assistant.config;

import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 统一的文件存储根目录。
 *
 * 背景：上传的头像/文章图片保存在 uploads/ 下，前端用 /uploads/xxx 访问。
 * 原实现用相对路径 Paths.get("uploads")，依赖进程工作目录——
 * 从项目根目录启动和从 backend/ 启动会指向不同位置，导致"图片存了却读不到"。
 *
 * 本类用应用 classpath（jar 或 target/classes）所在位置反推 backend 目录，
 * 保证无论从哪里启动，存和读都指向同一个 uploads 目录。
 * 也可通过环境变量 XINYU_UPLOAD_DIR 显式指定绝对路径覆盖。
 */
@Component
public class FileStorageConfig {

    /** 对外访问路径前缀，与前端 fileBaseUrl 拼接后即 /uploads/xxx */
    public static final String URL_PREFIX = "/uploads/";

    /** 数据库里存储的相对路径前缀 */
    public static final String RELATIVE_PREFIX = "uploads/";

    private final Path root;

    public FileStorageConfig() {
        String override = System.getenv("XINYU_UPLOAD_DIR");
        if (override != null && !override.isBlank()) {
            this.root = Paths.get(override).toAbsolutePath().normalize();
            return;
        }

        // 定位应用所在目录：jar 运行时 code-source 是 jar 文件；IDE 运行时是 target/classes
        Path appLocation;
        try {
            appLocation = Paths.get(FileStorageConfig.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI()).toAbsolutePath().normalize();
        } catch (Exception e) {
            appLocation = Paths.get("").toAbsolutePath().normalize();
        }

        // classpath 是 ...backend/target/classes 时，上两级即 backend/
        // classpath 是 ...backend/xxx.jar 时，上一级即 backend/
        if (appLocation.getFileName() != null && "classes".equals(appLocation.getFileName().toString())) {
            this.root = appLocation.getParent().getParent().resolve("uploads");
        } else if (appLocation.toString().endsWith(".jar")) {
            this.root = appLocation.getParent().resolve("uploads");
        } else {
            this.root = appLocation.resolve("uploads");
        }
    }

    /** 文件存储的绝对路径根目录 */
    public Path getRoot() {
        return root;
    }

    /** 把数据库里的相对路径（uploads/AVATAR/xxx.jpg）转成绝对路径 */
    public Path resolve(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return root;
        }
        String name = relativePath.startsWith(RELATIVE_PREFIX)
                ? relativePath.substring(RELATIVE_PREFIX.length())
                : relativePath.replaceFirst("^/+", "");
        return root.resolve(name).normalize();
    }
}
