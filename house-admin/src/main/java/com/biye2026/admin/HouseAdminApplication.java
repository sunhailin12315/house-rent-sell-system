package com.biye2026.admin;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 启动模块主类。
 * scanBasePackages 覆盖所有 com.biye2026.* 模块组件；@MapperScan 覆盖各模块 mapper。
 */
@SpringBootApplication(scanBasePackages = "com.biye2026")
@MapperScan("com.biye2026.**.mapper")
public class HouseAdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(HouseAdminApplication.class, args);
    }
}