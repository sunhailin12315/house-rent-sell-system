package com.biye2026.system.controller;

import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.system.domain.SysRole;
import com.biye2026.system.domain.dto.RoleMenuDTO;
import com.biye2026.system.domain.dto.SysRoleQuery;
import com.biye2026.system.service.SysRoleService;
import com.baomidou.mybatisplus.core.metadata.IPage;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色管理控制器：角色 CRUD + 角色菜单授权。
 */
@RestController
@RequestMapping("/system/role")
public class SysRoleController {

    @Autowired
    private SysRoleService roleService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('system:role:list')")
    public Result<PageResult<SysRole>> list(SysRoleQuery query) {
        IPage<SysRole> page = roleService.selectRolePage(query);
        return Result.success(PageUtil.toPageResult(page));
    }

    /** 全部角色（用户表单选择角色用，登录即可访问） */
    @GetMapping("/all")
    public Result<List<SysRole>> all() {
        return Result.success(roleService.selectRoleListAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('system:role:query')")
    public Result<SysRole> get(@PathVariable Long id) {
        return Result.success(roleService.selectRoleById(id));
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('system:role:add')")
    @Log(title = "角色管理", businessType = BusinessType.INSERT)
    public Result<Void> add(@RequestBody SysRole role) {
        roleService.insertRole(role);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.UPDATE)
    public Result<Void> edit(@RequestBody SysRole role) {
        roleService.updateRole(role);
        return Result.success();
    }

    @DeleteMapping("/{ids}")
    @PreAuthorize("@ss.hasPermi('system:role:remove')")
    @Log(title = "角色管理", businessType = BusinessType.DELETE)
    public Result<Void> remove(@PathVariable Long[] ids) {
        roleService.deleteRoleByIds(ids);
        return Result.success();
    }

    /** 角色已分配的菜单 ID（编辑回显） */
    @GetMapping("/menuIds/{roleId}")
    @PreAuthorize("@ss.hasPermi('system:role:query')")
    public Result<List<Long>> menuIds(@PathVariable Long roleId) {
        return Result.success(roleService.selectMenuListByRoleId(roleId));
    }

    /** 角色菜单授权 */
    @PutMapping("/menus")
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.GRANT)
    public Result<Void> assignMenus(@Valid @RequestBody RoleMenuDTO dto) {
        roleService.insertRoleMenus(dto.getRoleId(), dto.getMenuIds());
        return Result.success();
    }
}