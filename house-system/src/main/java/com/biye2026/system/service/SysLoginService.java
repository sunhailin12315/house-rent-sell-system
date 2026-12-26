package com.biye2026.system.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.security.domain.LoginUser;
import com.biye2026.security.token.TokenService;
import com.biye2026.system.domain.SysRole;
import com.biye2026.system.domain.SysUser;
import com.biye2026.system.domain.dto.LoginBody;
import com.biye2026.system.domain.dto.RegisterBody;
import com.biye2026.system.mapper.SysRoleMapper;
import com.biye2026.system.mapper.SysUserMapper;
import com.biye2026.system.mapper.SysUserRoleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 登录服务：认证、令牌、登出、注册。
 * 认证采用"加载用户 + BCrypt 比对"的显式方式（无状态 JWT 体系下无需 AuthenticationManager）。
 */
@Service
public class SysLoginService {

    @Autowired
    private UserDetailsService userDetailsService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private TokenService tokenService;
    @Autowired
    private SysUserMapper userMapper;
    @Autowired
    private SysRoleMapper roleMapper;
    @Autowired
    private SysUserRoleMapper userRoleMapper;

    /** 登录：返回 JWT 令牌 */
    public String login(LoginBody body) {
        LoginUser loginUser;
        try {
            loginUser = (LoginUser) userDetailsService.loadUserByUsername(body.getUsername());
        } catch (UsernameNotFoundException e) {
            // 不泄露"用户是否存在"，统一提示
            throw new BusinessException("用户名或密码错误");
        }
        // 用户停用等 BusinessException 向上抛出
        if (!passwordEncoder.matches(body.getPassword(), loginUser.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        // 登录顶替：先失效旧令牌（发布 UserInvalidatedEvent，关闭该账号既有 WebSocket 连接），再签发新令牌
        tokenService.deleteLoginUser(loginUser.getUsername());
        return tokenService.createToken(loginUser);
    }

    /** 登出：删除令牌缓存 */
    public void logout(String username) {
        tokenService.deleteLoginUser(username);
    }

    /** 注册：会员自助注册，默认分配 MEMBER 角色 */
    public void register(RegisterBody body) {
        if (!body.getPassword().equals(body.getConfirmPassword())) {
            throw new BusinessException("两次输入的密码不一致");
        }
        Long exist = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, body.getUsername()));
        if (exist != null && exist > 0) {
            throw new BusinessException("用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(body.getUsername());
        user.setPassword(passwordEncoder.encode(body.getPassword()));
        user.setNickname(StrUtil.isBlank(body.getNickname()) ? body.getUsername() : body.getNickname());
        user.setMobile(body.getMobile());
        user.setEmail(body.getEmail());
        user.setUserType("MEMBER");
        user.setStatus(0);
        userMapper.insert(user);

        SysRole memberRole = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleKey, "MEMBER"));
        if (memberRole != null) {
            userRoleMapper.insert(user.getId(), memberRole.getId());
        }
    }
}