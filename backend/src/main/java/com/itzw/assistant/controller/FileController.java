package com.itzw.assistant.controller;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import com.itzw.assistant.common.Result;
import com.itzw.assistant.config.FileStorageConfig;
import com.itzw.assistant.exception.BusinessException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * 文件上传接口（封面图等）
 * 路径 /api/file/upload，与前端 admin.js 的 uploadFile 一致。
 *
 * 上传约定：
 *   - 前端 baseURL 是 /api，这里 @RequestMapping("/api/file")，最终是 /api/file/upload
 *   - 文件保存到项目根目录 uploads/业务类型/年月/随机名.后缀
 *   - 返回相对路径（如 uploads/ARTICLE/2026/10/xxx.jpg），前端用 fileBaseUrl 拼成完整地址
 */
@RestController
@RequestMapping("/api/file")
public class FileController {

    private final FileStorageConfig fileStorageConfig;

    public FileController(FileStorageConfig fileStorageConfig) {
        this.fileStorageConfig = fileStorageConfig;
    }

    @PostMapping("/upload")
    public Result<Map<String, String>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "businessType", required = false) String businessType,
            @RequestParam(value = "businessId", required = false) String businessId,
            @RequestParam(value = "businessField", required = false) String businessField) {

        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }

        // 1. 校验扩展名（只允许图片，如需其他类型可扩展）
        String originalFilename = file.getOriginalFilename();
        String ext = FileUtil.extName(originalFilename);
        boolean isImage = "jpg".equalsIgnoreCase(ext) || "jpeg".equalsIgnoreCase(ext)
                || "png".equalsIgnoreCase(ext) || "gif".equalsIgnoreCase(ext)
                || "webp".equalsIgnoreCase(ext);
        if (!isImage) {
            throw new BusinessException("仅支持上传图片(jpg/png/gif/webp)");
        }

        // 2. 校验文件真实内容（魔术数字），防止把任意内容伪装成图片上传
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException("读取上传文件失败：" + e.getMessage());
        }
        if (!matchesImageMagic(bytes)) {
            throw new BusinessException("图片内容校验失败，请上传真实的图片文件");
        }

        // 3. 生成存储相对路径：uploads/{业务类型}/{年月}/{uuid}.{后缀}（写入数据库）
        String biz = businessType == null || businessType.isBlank() ? "COMMON" : businessType;
        String yearMonth = DateUtil.format(DateUtil.date(), "yyyy-MM");
        String relativePath = FileStorageConfig.RELATIVE_PREFIX + biz + "/" + yearMonth + "/"
                + IdUtil.fastSimpleUUID() + "." + ext;

        try {
            // 文件写到统一配置的绝对目录，不依赖启动工作目录
            Path absolute = fileStorageConfig.resolve(relativePath);
            Files.createDirectories(absolute.getParent());
            Files.write(absolute, bytes);
        } catch (IOException e) {
            throw new BusinessException("文件保存失败：" + e.getMessage());
        }

        return Result.success(Map.of("filePath", relativePath));
    }

    /**
     * 校验字节流是否为常见图片格式的文件头（魔术数字）：
     *   JPEG: FF D8 FF
     *   PNG : 89 50 4E 47 0D 0A 1A 0A
     *   GIF : GIF87a / GIF89a
     *   WEBP: RIFF ? ? ? ? WEBP
     */
    private boolean matchesImageMagic(byte[] b) {
        if (b == null || b.length < 12) {
            return false;
        }
        // JPEG
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return true;
        }
        // PNG
        if ((b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return true;
        }
        // GIF
        if (b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8'
                && (b[4] == '7' || b[4] == '9') && b[5] == 'a') {
            return true;
        }
        // WEBP
        return b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
    }
}
