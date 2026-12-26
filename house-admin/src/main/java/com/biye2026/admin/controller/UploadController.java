package com.biye2026.admin.controller;

import com.biye2026.common.core.domain.Result;
import com.biye2026.common.exception.BusinessException;
import cn.hutool.core.util.IdUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Set;

/**
 * 通用文件上传控制器（房源图片/头像等）。
 * 存储：house.upload.path（默认 ./upload）下按 yyyy/MM/dd 分目录；
 * 访问：house.upload.prefix（默认 /profile）静态映射，见 WebMvcConfig。
 * 返回相对 URL，前端拼接展示。登录用户均可上传（anyRequest 已要求认证）。
 */
@RestController
@RequestMapping("/common")
public class UploadController {

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "gif", "bmp", "webp");

    @Value("${house.upload.path:./upload}")
    private String uploadPath;

    @Value("${house.upload.prefix:/profile}")
    private String prefix;

    @PostMapping("/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase();
        }
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BusinessException("仅支持图片格式：" + String.join("/", ALLOWED_EXT));
        }
        LocalDate today = LocalDate.now();
        String datePath = today.getYear() + "/"
                + String.format("%02d", today.getMonthValue()) + "/"
                + String.format("%02d", today.getDayOfMonth());
        String fileName = IdUtil.fastSimpleUUID() + "." + ext;
        try {
            Path dir = Paths.get(uploadPath).toAbsolutePath().normalize().resolve(datePath);
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(fileName).toFile());
        } catch (IOException e) {
            throw new BusinessException("文件保存失败：" + e.getMessage());
        }
        return Result.success(prefix + "/" + datePath + "/" + fileName);
    }
}