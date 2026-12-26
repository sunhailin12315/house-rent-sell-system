package com.biye2026.security.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 登录用户模型（对应论文中缓存的用户信息）。实现 UserDetails，承载角色与权限集合。
 * 由 house-system 的 UserDetailsServiceImpl 装配，缓存在 CacheService 中。
 */
@Data
public class LoginUser implements UserDetails {

    private static final long serialVersionUID = 1L;

    private Long userId;
    private String username;
    private String nickname;
    private String avatar;

    /** 密码（BCrypt 密文），仅登录校验用，不返回前端 */
    @JsonIgnore
    private String password;

    /** 当前令牌 */
    private String token;
    /** 登录时间戳 */
    private Long loginTime;

    /** 角色标识集合，如 ADMIN / AGENT / MEMBER */
    private Set<String> roles = new HashSet<>();
    /** 权限标识集合，如 system:user:list；超管为 *:*:* */
    private Set<String> permissions = new HashSet<>();
    /** 是否超级管理员 */
    private Boolean admin = false;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (permissions == null || permissions.isEmpty()) {
            return Collections.emptyList();
        }
        return permissions.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}