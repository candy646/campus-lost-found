package com.dianchi.lostfound.service;

import com.dianchi.lostfound.common.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.UUID;

@Service
public class FileStorageService {

    private final Path rootDir;

    public FileStorageService(@Value("${app.upload-dir:uploads}") String uploadDir) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    /** 单张图片大小上限 5MB */
    private static final long MAX_SIZE = 5L * 1024 * 1024;
    /** 允许的图片扩展名，避免上传脚本等非图片内容 */
    private static final java.util.Set<String> ALLOWED_EXT =
            java.util.Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp", ".bmp");

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的图片");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException("图片不能超过 5MB，请压缩后再上传");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BusinessException("只支持上传图片文件");
        }
        String original = StringUtils.cleanPath(file.getOriginalFilename() == null ? "image" : file.getOriginalFilename());
        String ext = (original.contains(".") ? original.substring(original.lastIndexOf('.')) : ".png").toLowerCase();
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BusinessException("图片格式仅支持 jpg / png / gif / webp / bmp");
        }
        String datePath = LocalDate.now().toString();
        String filename = UUID.randomUUID().toString().replace("-", "") + ext;
        try {
            Path targetDir = rootDir.resolve(datePath);
            Files.createDirectories(targetDir);
            file.transferTo(targetDir.resolve(filename));
        } catch (IOException e) {
            throw new BusinessException("图片保存失败：" + e.getMessage());
        }
        return "/uploads/" + datePath + "/" + filename;
    }
}
