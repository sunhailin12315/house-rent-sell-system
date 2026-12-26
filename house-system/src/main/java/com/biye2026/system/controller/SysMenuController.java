package com.biye2026.system.controller;

import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.system.domain.SysMenu;
import com.biye2026.system.domain.dto.SysMenuQuery;
import com.biye2026.system.domain.vo.TreeSelect;
import com.biye2026.system.service.SysMenuService;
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
 * 菜单管理控制器：菜单树、树形下拉、菜单 CRUD。
 */
@RestController
@RequestMapping("/system/menu")
public class SysMenuController {

    @Autowired
    private SysMenuService menuService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('system:menu:list')")
    public Result<List<SysMenu>> list(SysMenuQuery query) {
        List<SysMenu> menus = menuService.selectMenuList(query);
        return Result.success(menuService.buildMenuTree(menus));
    }

    /** 菜单树形下拉（角色授权用） */
    @GetMapping("/treeselect")
    public Result<List<TreeSelect>> treeselect() {
        return Result.success(menuService.buildMenuTreeSelect());
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('system:menu:query')")
    public Result<SysMenu> get(@PathVariable Long id) {
        return Result.success(menuService.selectMenuById(id));
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('system:menu:add')")
    @Log(title = "菜单管理", businessType = BusinessType.INSERT)
    public Result<Void> add(@RequestBody SysMenu menu) {
        menuService.insertMenu(menu);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @Log(title = "菜单管理", businessType = BusinessType.UPDATE)
    public Result<Void> edit(@RequestBody SysMenu menu) {
        menuService.updateMenu(menu);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('system:menu:remove')")
    @Log(title = "菜单管理", businessType = BusinessType.DELETE)
    public Result<Void> remove(@PathVariable Long id) {
        menuService.deleteMenuById(id);
        return Result.success();
    }
}