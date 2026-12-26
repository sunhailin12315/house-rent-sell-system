package com.biye2026.admin.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Web MVC 配置：上传目录静态资源映射（/profile/** -> house.upload.path）。
 * 对应论文"图片上传后通过相对路径访问"的实现。
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${house.upload.path:./upload}")
    private String uploadPath;

    @Value("${house.upload.prefix:/profile}")
    private String prefix;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path abs = Paths.get(uploadPath).toAbsolutePath().normalize();
        registry.addResourceHandler(prefix + "/**")
                .addResourceLocations("file:" + abs + File.separator);
    }
}