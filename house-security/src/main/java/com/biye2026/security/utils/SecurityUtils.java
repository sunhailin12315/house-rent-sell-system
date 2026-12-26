package com.biye2026.security.utils;

import com.biye2026.common.core.domain.ResultCode;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.security.domain.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 安全工具：从 SecurityContext 获取当前登录用户。
 * 对应论文 SecurityContextHolder.getContext().getAuthentication().getName() 的增强版。
 */
public class SecurityUtils {

    /** 获取当前登录用户，未登录返回 null */
    public static LoginUser getLoginUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginUser loginUser) {
            return loginUser;
        }
        return null;
    }

    /** 获取当前登录用户，未登录抛出 401 */
    public static LoginUser getLoginUserStrict() {
        LoginUser loginUser = getLoginUser();
        if (loginUser == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), ResultCode.UNAUTHORIZED.getMsg());
        }
        return loginUser;
    }

    public static String getUsername() {
        return getLoginUserStrict().getUsername();
    }

    public static Long getUserId() {
        return getLoginUserStrict().getUserId();
    }

    public static boolean isAdmin() {
        LoginUser loginUser = getLoginUser();
        return loginUser != null && Boolean.TRUE.equals(loginUser.getAdmin());
    }

    private SecurityUtils() {
    }
}