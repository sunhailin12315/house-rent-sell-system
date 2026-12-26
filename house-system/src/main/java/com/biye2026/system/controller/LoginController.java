package com.biye2026.system.controller;

import com.biye2026.common.core.domain.Result;
import com.biye2026.security.domain.LoginUser;
import com.biye2026.security.utils.SecurityUtils;
import com.biye2026.system.domain.SysUser;
import com.biye2026.system.domain.dto.LoginBody;
import com.biye2026.system.domain.dto.RegisterBody;
import com.biye2026.system.domain.vo.RouterVo;
import com.biye2026.system.domain.vo.UserInfoVo;
import com.biye2026.system.service.SysLoginService;
import com.biye2026.system.service.SysMenuService;
import com.biye2026.system.service.SysUserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 认证控制器：登录、登出、获取用户信息、获取路由、注册。
 * /login 与 /register 为放行接口，其余需登录。
 */
@RestController
public class LoginController {

    @Autowired
    private SysLoginService loginService;
    @Autowired
    private SysUserService userService;
    @Autowired
    private SysMenuService menuService;

    /** 登录：返回 JWT 令牌 */
    @PostMapping("/login")
    public Result<String> login(@Valid @RequestBody LoginBody body) {
        String token = loginService.login(body);
        return Result.success("登录成功", token);
    }

    /** 注册：会员自助注册 */
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterBody body) {
        loginService.register(body);
        return Result.success("注册成功", null);
    }

    /** 登出：删除令牌缓存 */
    @PostMapping("/logout")
    public Result<Void> logout() {
        loginService.logout(SecurityUtils.getUsername());
        return Result.success("退出成功", null);
    }

    /** 获取当前用户信息 + 角色 + 权限 */
    @GetMapping("/getInfo")
    public Result<UserInfoVo> getInfo() {
        LoginUser loginUser = SecurityUtils.getLoginUserStrict();
        SysUser user = userService.selectUserById(loginUser.getUserId());
        UserInfoVo vo = new UserInfoVo();
        vo.setUser(user);
        vo.setRoles(loginUser.getRoles());
        vo.setPermissions(loginUser.getPermissions());
        return Result.success(vo);
    }

    /** 获取当前用户的路由（侧边栏菜单） */
    @GetMapping("/getRouters")
    public Result<List<RouterVo>> getRouters() {
        LoginUser loginUser = SecurityUtils.getLoginUserStrict();
        return Result.success(menuService.buildRouters(loginUser));
    }
}