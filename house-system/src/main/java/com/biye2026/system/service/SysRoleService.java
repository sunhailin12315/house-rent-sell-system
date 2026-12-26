package com.biye2026.system.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.system.domain.SysRole;
import com.biye2026.system.domain.dto.SysRoleQuery;
import com.biye2026.system.mapper.SysRoleMapper;
import com.biye2026.system.mapper.SysRoleMenuMapper;
import com.biye2026.system.mapper.SysUserRoleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 角色服务：角色 CRUD、唯一校验、删除保护、角色-菜单授权。
 */
@Service
public class SysRoleService extends ServiceImpl<SysRoleMapper, SysRole> {

    @Autowired
    private SysUserRoleMapper userRoleMapper;
    @Autowired
    private SysRoleMenuMapper roleMenuMapper;

    public List<SysRole> selectRoleListAll() {
        return this.list(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getRoleSort));
    }

    public IPage<SysRole> selectRolePage(SysRoleQuery query) {
        LambdaQueryWrapper<SysRole> qw = new LambdaQueryWrapper<>();
        if (query != null) {
            if (StrUtil.isNotBlank(query.getName())) {
                qw.like(SysRole::getName, query.getName());
            }
            if (StrUtil.isNotBlank(query.getRoleKey())) {
                qw.like(SysRole::getRoleKey, query.getRoleKey());
            }
            if (query.getStatus() != null) {
                qw.eq(SysRole::getStatus, query.getStatus());
            }
        }
        qw.orderByAsc(SysRole::getRoleSort);
        return this.page(PageUtil.initMpPage(query), qw);
    }

    public SysRole selectRoleById(Long id) {
        return this.getById(id);
    }

    public int insertRole(SysRole role) {
        checkRoleUnique(role);
        return baseMapper.insert(role);
    }

    public int updateRole(SysRole role) {
        checkRoleUnique(role);
        return baseMapper.updateById(role);
    }

    private void checkRoleUnique(SysRole role) {
        long id = role.getId() == null ? -1L : role.getId();
        Long nameCount = baseMapper.selectCount(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getName, role.getName()).ne(SysRole::getId, id));
        if (nameCount != null && nameCount > 0) {
            throw new BusinessException("角色名称已存在");
        }
        Long keyCount = baseMapper.selectCount(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleKey, role.getRoleKey()).ne(SysRole::getId, id));
        if (keyCount != null && keyCount > 0) {
            throw new BusinessException("角色标识已存在");
        }
    }

    public int deleteRoleByIds(Long[] ids) {
        for (Long id : ids) {
            SysRole role = this.getById(id);
            if (role == null) {
                continue;
            }
            if ("ADMIN".equals(role.getRoleKey())) {
                throw new BusinessException("不能删除超级管理员角色");
            }
            int userCount = userRoleMapper.countUserRoleByRoleId(id);
            if (userCount > 0) {
                throw new BusinessException("角色已分配给用户，不能删除");
            }
            roleMenuMapper.deleteByRoleId(id);
            baseMapper.deleteById(id);
        }
        return ids.length;
    }

    /** 角色-菜单授权：先删后插 */
    public int insertRoleMenus(Long roleId, Long[] menuIds) {
        roleMenuMapper.deleteByRoleId(roleId);
        if (menuIds != null) {
            for (Long menuId : menuIds) {
                if (menuId != null) {
                    roleMenuMapper.insert(roleId, menuId);
                }
            }
        }
        return 1;
    }

    public List<Long> selectMenuListByRoleId(Long roleId) {
        return roleMenuMapper.selectMenuIdsByRoleId(roleId);
    }
}