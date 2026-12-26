package com.biye2026.common.annotation;

import com.biye2026.common.enums.BusinessType;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解（对应论文 @SystemLog(about=..., type=..., doType=...)）。
 * 标注在 Controller 方法上，由 house-system 的 LogAspect 拦截并落库到 sys_oper_log。
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Log {

    /** 模块标题，如 "用户管理" */
    String title() default "";

    /** 业务类型 */
    BusinessType businessType() default BusinessType.OTHER;

    /** 是否记录请求参数 */
    boolean isSaveRequestData() default true;

    /** 是否记录响应数据 */
    boolean isSaveResponseData() default false;
}