package com.biye2026.system.controller;

import com.alibaba.excel.EasyExcel;
import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.security.utils.SecurityUtils;
import com.biye2026.system.domain.SysUser;
import com.biye2026.system.domain.dto.ChangePasswordDto;
import com.biye2026.system.domain.dto.SysUserExcel;
import com.biye2026.system.domain.dto.SysUserQuery;
import com.biye2026.system.service.SysUserService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 用户管理控制器（管理员）。含个人中心接口（任何登录用户）。
 */
@RestController
@RequestMapping("/system/user")
public class SysUserController {

    @Autowired
    private SysUserService userService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('system:user:list')")
    public Result<PageResult<SysUser>> list(SysUserQuery query) {
        IPage<SysUser> page = userService.selectUserPage(query);
        return Result.success(PageUtil.toPageResult(page));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('system:user:query')")
    public Result<SysUser> get(@PathVariable Long id) {
        return Result.success(userService.selectUserById(id));
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('system:user:add')")
    @Log(title = "用户管理", businessType = BusinessType.INSERT)
    public Result<Void> add(@RequestBody SysUser user) {
        userService.insertUser(user);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("@ss.hasPermi('system:user:edit')")
    @Log(title = "用户管理", businessType = BusinessType.UPDATE)
    public Result<Void> edit(@RequestBody SysUser user) {
        userService.updateUser(user);
        return Result.success();
    }

    @DeleteMapping("/{ids}")
    @PreAuthorize("@ss.hasPermi('system:user:remove')")
    @Log(title = "用户管理", businessType = BusinessType.DELETE)
    public Result<Void> remove(@PathVariable Long[] ids) {
        userService.deleteUserByIds(ids);
        return Result.success();
    }

    @PutMapping("/resetPwd")
    @PreAuthorize("@ss.hasPermi('system:user:resetPwd')")
    @Log(title = "用户管理", businessType = BusinessType.RESET_PWD)
    public Result<Void> resetPwd(@RequestBody SysUser user) {
        userService.resetPwd(user);
        return Result.success();
    }

    @PutMapping("/changeStatus")
    @PreAuthorize("@ss.hasPermi('system:user:edit')")
    @Log(title = "用户管理", businessType = BusinessType.UPDATE)
    public Result<Void> changeStatus(@RequestBody SysUser user) {
        userService.updateUserStatus(user);
        return Result.success();
    }

    /** Excel 导出（按查询条件） */
    @GetMapping("/export")
    @PreAuthorize("@ss.hasPermi('system:user:export')")
    @Log(title = "用户管理", businessType = BusinessType.EXPORT)
    public void export(HttpServletResponse response, SysUserQuery query) throws IOException {
        List<SysUserExcel> list = userService.exportList(query);
        if (list.isEmpty()) {
            throw new BusinessException("导出数据为空");
        }
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String fileName = URLEncoder.encode("用户数据", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment; filename*=utf-8''" + fileName + ".xlsx");
        EasyExcel.write(response.getOutputStream(), SysUserExcel.class).sheet("用户数据").doWrite(list);
    }

    /** Excel 导入（整表校验，全部通过才落库；初始密码留空默认 123456） */
    @PostMapping("/import")
    @PreAuthorize("@ss.hasPermi('system:user:import')")
    @Log(title = "用户管理", businessType = BusinessType.IMPORT)
    public Result<String> importData(@RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请上传Excel文件");
        }
        String name = file.getOriginalFilename();
        if (name == null || !(name.toLowerCase().endsWith(".xlsx") || name.toLowerCase().endsWith(".xls"))) {
            throw new BusinessException("仅支持 .xlsx / .xls 文件");
        }
        List<SysUserExcel> rows;
        try (InputStream in = file.getInputStream()) {
            rows = EasyExcel.read(in).head(SysUserExcel.class).sheet().doReadSync();
        }
        return Result.success(userService.importUsers(rows));
    }

    // ---------------- 个人中心（任何登录用户） ----------------

    @GetMapping("/profile")
    public Result<SysUser> profile() {
        return Result.success(userService.selectUserById(SecurityUtils.getUserId()));
    }

    @PutMapping("/profile")
    @Log(title = "个人中心", businessType = BusinessType.UPDATE)
    public Result<Void> updateProfile(@RequestBody SysUser user) {
        userService.updateUserProfile(user);
        return Result.success();
    }

    @PutMapping("/profile/updatePwd")
    @Log(title = "个人中心", businessType = BusinessType.UPDATE_PWD)
    public Result<Void> updatePwd(@Valid @RequestBody ChangePasswordDto dto) {
        userService.changePassword(dto);
        return Result.success();
    }
}