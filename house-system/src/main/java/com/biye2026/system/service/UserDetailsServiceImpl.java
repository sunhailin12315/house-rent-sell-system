package com.biye2026.system.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.security.domain.LoginUser;
import com.biye2026.system.domain.SysRole;
import com.biye2026.system.domain.SysUser;
import com.biye2026.system.mapper.SysRoleMapper;
import com.biye2026.system.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * UserDetails 实现：按用户名加载用户 + 角色 + 权限，装配 LoginUser。
 * 供登录认证与令牌回源使用。超管(ADMIN 角色)权限置为 *:*:*。
 */
@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired
    private SysUserMapper userMapper;
    @Autowired
    private SysRoleMapper roleMapper;
    @Autowired
    private SysMenuService menuService;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在：" + username);
        }
        if (user.getStatus() != null && user.getStatus() == 1) {
            throw new BusinessException("用户已停用，请联系管理员");
        }

        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(user.getId());
        loginUser.setUsername(user.getUsername());
        loginUser.setNickname(user.getNickname());
        loginUser.setAvatar(user.getAvatar());
        loginUser.setPassword(user.getPassword());

        List<SysRole> roles = roleMapper.selectRolesByUserId(user.getId());
        Set<String> roleKeys = roles.stream()
                .map(SysRole::getRoleKey)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toSet());
        loginUser.setRoles(roleKeys);

        boolean isAdmin = roleKeys.contains("ADMIN");
        loginUser.setAdmin(isAdmin);

        Set<String> permissions;
        if (isAdmin) {
            permissions = new HashSet<>();
            permissions.add("*:*:*");
        } else {
            permissions = menuService.selectPermsByUserId(user.getId());
        }
        loginUser.setPermissions(permissions);
        return loginUser;
    }
}