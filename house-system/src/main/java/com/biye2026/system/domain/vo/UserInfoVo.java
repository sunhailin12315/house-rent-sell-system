package com.biye2026.system.domain.vo;

import com.biye2026.system.domain.SysUser;
import lombok.Data;

import java.util.Set;

/**
 * /getInfo 返回：当前用户信息 + 角色 + 权限。
 */
@Data
public class UserInfoVo {

    private SysUser user;
    private Set<String> roles;
    private Set<String> permissions;
}