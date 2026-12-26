package com.biye2026.security.handler;

import com.biye2026.common.core.domain.Result;
import com.biye2026.common.core.domain.ResultCode;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 方法级权限拒绝（@PreAuthorize）异常处理。
 * 方法安全 AOP 在控制器调用链内抛出的 AccessDeniedException 由 MVC 异常解析器捕获；
 * 若无本 advice，它会落入 house-common 的兜底 Exception handler（返回 500"系统内部错误"），
 * 语义错误且误导排查。本 advice 以最高优先级先行匹配，映射为 403"没有访问权限"。
 * （house-common 不依赖 spring-security，故此处理器放在 security 模块，保持分层。）
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class MethodSecurityExceptionHandler {

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<Void> handleAccessDenied(AccessDeniedException e) {
        return Result.error(ResultCode.FORBIDDEN.getCode(), ResultCode.FORBIDDEN.getMsg());
    }
}