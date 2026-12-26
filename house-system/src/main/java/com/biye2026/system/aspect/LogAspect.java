package com.biye2026.system.aspect;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.biye2026.common.annotation.Log;
import com.biye2026.security.utils.SecurityUtils;
import com.biye2026.system.domain.SysOperLog;
import com.biye2026.system.service.SysOperLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 操作日志切面：拦截 @Log 注解方法，记录操作人、请求、结果、耗时、异常并落库。
 * 日志记录失败不影响主业务（异常被吞掉）。
 */
@Aspect
@Component
public class LogAspect {

    private static final int MAX_LEN = 2000;

    @Autowired
    private SysOperLogService operLogService;

    @Around("@annotation(com.biye2026.common.annotation.Log)")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        long start = System.currentTimeMillis();
        Object result = null;
        Exception exception = null;
        try {
            result = point.proceed();
            return result;
        } catch (Exception e) {
            exception = e;
            throw e;
        } finally {
            try {
                saveLog(point, result, exception, System.currentTimeMillis() - start);
            } catch (Exception ignore) {
                // 日志失败不影响业务
            }
        }
    }

    private void saveLog(ProceedingJoinPoint point, Object result, Exception exception, long costTime) {
        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();
        Log logAnno = method.getAnnotation(Log.class);
        if (logAnno == null) {
            return;
        }
        SysOperLog operLog = new SysOperLog();
        operLog.setTitle(logAnno.title());
        operLog.setBusinessType(logAnno.businessType().name());
        operLog.setMethod(point.getTarget().getClass().getSimpleName() + "." + method.getName());

        HttpServletRequest request = currentRequest();
        if (request != null) {
            operLog.setRequestMethod(request.getMethod());
            operLog.setOperUrl(request.getRequestURI());
            operLog.setOperIp(getClientIp(request));
        }
        operLog.setOperName(currentUsername());

        if (logAnno.isSaveRequestData()) {
            operLog.setOperParam(truncate(serializeArgs(point.getArgs())));
        }
        if (exception != null) {
            operLog.setStatus(1);
            operLog.setErrorMsg(truncate(exception.getMessage()));
        } else {
            operLog.setStatus(0);
            if (logAnno.isSaveResponseData()) {
                operLog.setJsonResult(truncate(toJson(result)));
            }
        }
        operLog.setCostTime(costTime);
        operLog.setOperTime(LocalDateTime.now());
        operLogService.insertOperLog(operLog);
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes == null ? null : attributes.getRequest();
    }

    private String currentUsername() {
        try {
            return SecurityUtils.getUsername();
        } catch (Exception e) {
            return "";
        }
    }

    private String serializeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "";
        }
        List<Object> safe = new ArrayList<>();
        for (Object arg : args) {
            if (arg == null
                    || arg instanceof HttpServletRequest
                    || arg instanceof HttpServletResponse
                    || arg instanceof MultipartFile) {
                continue;
            }
            safe.add(arg);
        }
        return toJson(safe);
    }

    private String toJson(Object obj) {
        try {
            return JSONUtil.toJsonStr(obj);
        } catch (Exception e) {
            return "[序列化失败]";
        }
    }

    private String truncate(String text) {
        if (StrUtil.isBlank(text)) {
            return "";
        }
        return text.length() > MAX_LEN ? text.substring(0, MAX_LEN) : text;
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (StrUtil.isNotBlank(ip) && !"unknown".equalsIgnoreCase(ip)) {
            ip = ip.split(",")[0].trim();
        }
        if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }
}