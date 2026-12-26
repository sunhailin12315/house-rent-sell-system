package com.biye2026.security.service;

import cn.hutool.core.collection.CollUtil;
import com.biye2026.common.constant.Constants;
import com.biye2026.security.domain.LoginUser;
import com.biye2026.security.utils.SecurityUtils;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 权限校验 Bean，注册名为 "ss"，供 @PreAuthorize("@ss.hasPermi('...')") 使用。
 * 支持通配符权限（如 system:user:* 匹配 system:user:list）与超管 *:*:* 放行。
 */
@Component("ss")
public class PermissionService {

    /** 是否拥有指定权限 */
    public boolean hasPermi(String permission) {
        LoginUser user = SecurityUtils.getLoginUser();
        return user != null && hasPermission(user.getPermissions(), permission);
    }

    /** 是否拥有任意一个权限（OR 关系） */
    public boolean hasPermiAny(String... permissions) {
        LoginUser user = SecurityUtils.getLoginUser();
        if (user == null || permissions == null) {
            return false;
        }
        for (String p : permissions) {
            if (hasPermission(user.getPermissions(), p)) {
                return true;
            }
        }
        return false;
    }

    /** 是否拥有指定角色 */
    public boolean hasRole(String role) {
        LoginUser user = SecurityUtils.getLoginUser();
        if (user == null) {
            return false;
        }
        if (Boolean.TRUE.equals(user.getAdmin())) {
            return true;
        }
        return user.getRoles() != null && user.getRoles().contains(role);
    }

    /** 是否拥有任意一个角色 */
    public boolean hasAnyRole(String... roles) {
        LoginUser user = SecurityUtils.getLoginUser();
        if (user == null || roles == null) {
            return false;
        }
        if (Boolean.TRUE.equals(user.getAdmin())) {
            return true;
        }
        for (String r : roles) {
            if (user.getRoles() != null && user.getRoles().contains(r)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasPermission(Set<String> permissions, String permission) {
        if (CollUtil.isEmpty(permissions) || permission == null) {
            return false;
        }
        if (permissions.contains(Constants.ALL_PERMISSION)) {
            return true;
        }
        for (String p : permissions) {
            if (p.equals(permission)) {
                return true;
            }
            if (p.contains("*") && permission.matches(p.replace("*", ".*"))) {
                return true;
            }
        }
        return false;
    }
}