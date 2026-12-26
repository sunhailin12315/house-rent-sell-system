package com.biye2026.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.biye2026.common.core.domain.PageQuery;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.security.domain.LoginUser;
import com.biye2026.system.domain.SysMenu;
import com.biye2026.system.domain.dto.SysMenuQuery;
import com.biye2026.system.domain.vo.MenuMetaVo;
import com.biye2026.system.domain.vo.RouterVo;
import com.biye2026.system.domain.vo.TreeSelect;
import com.biye2026.system.mapper.SysMenuMapper;
import com.biye2026.system.mapper.SysRoleMenuMapper;
import cn.hutool.core.util.StrUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 菜单服务：菜单树、路由树（/getRouters）、权限标识、菜单 CRUD 与角色菜单树。
 */
@Service
public class SysMenuService extends ServiceImpl<SysMenuMapper, SysMenu> {

    @Autowired
    private SysRoleMenuMapper roleMenuMapper;

    /** 菜单列表（带过滤） */
    public List<SysMenu> selectMenuList(SysMenuQuery query) {
        LambdaQueryWrapper<SysMenu> qw = new LambdaQueryWrapper<>();
        if (query != null) {
            if (StrUtil.isNotBlank(query.getMenuName())) {
                qw.like(SysMenu::getMenuName, query.getMenuName());
            }
            if (StrUtil.isNotBlank(query.getStatus())) {
                qw.eq(SysMenu::getStatus, query.getStatus());
            }
        }
        qw.orderByAsc(SysMenu::getParentId).orderByAsc(SysMenu::getOrderNum);
        return this.list(qw);
    }

    /** 构建菜单树 */
    public List<SysMenu> buildMenuTree(List<SysMenu> menus) {
        List<SysMenu> roots = new ArrayList<>();
        for (SysMenu m : menus) {
            if (m.getParentId() == null || m.getParentId() == 0L) {
                roots.add(m);
            }
        }
        for (SysMenu root : roots) {
            childrenConvert(root, menus);
        }
        return roots;
    }

    private void childrenConvert(SysMenu parent, List<SysMenu> all) {
        List<SysMenu> children = new ArrayList<>();
        for (SysMenu m : all) {
            if (parent.getId().equals(m.getParentId())) {
                children.add(m);
            }
        }
        children.sort(Comparator.comparing(SysMenu::getOrderNum,
                Comparator.nullsLast(Comparator.naturalOrder())));
        parent.setChildren(children);
        for (SysMenu c : children) {
            childrenConvert(c, all);
        }
    }

    /** 构建前端路由（/getRouters） */
    public List<RouterVo> buildRouters(LoginUser loginUser) {
        List<SysMenu> menus;
        if (Boolean.TRUE.equals(loginUser.getAdmin())) {
            // 超管路由树默认全量菜单；在线聊天（450）按功能约定仅面向会员/卖方，管理员只保留聊天监管
            menus = baseMapper.selectMenuTreeAll().stream()
                    .filter(m -> !Long.valueOf(450L).equals(m.getId()))
                    .toList();
        } else {
            menus = baseMapper.selectMenuTreeByUserId(loginUser.getUserId());
        }
        List<SysMenu> tree = buildMenuTree(menus);
        return convertToRouters(tree);
    }

    private List<RouterVo> convertToRouters(List<SysMenu> menus) {
        List<RouterVo> routers = new ArrayList<>();
        if (menus == null) {
            return routers;
        }
        for (SysMenu m : menus) {
            RouterVo r = new RouterVo();
            r.setHidden("1".equals(m.getVisible()));
            r.setName(buildRouteName(m));
            r.setPath(m.getPath());
            r.setMeta(new MenuMetaVo(m.getMenuName(), m.getIcon()));
            if ("M".equals(m.getMenuType())) {
                r.setComponent(null);
                r.setRedirect("noRedirect");
                r.setAlwaysShow(true);
                r.setChildren(convertToRouters(m.getChildren()));
            } else {
                r.setComponent(m.getComponent());
                if (m.getChildren() != null && !m.getChildren().isEmpty()) {
                    r.setChildren(convertToRouters(m.getChildren()));
                }
            }
            routers.add(r);
        }
        return routers;
    }

    private String buildRouteName(SysMenu m) {
        String path = StrUtil.isBlank(m.getPath()) ? m.getMenuName() : m.getPath();
        return StrUtil.upperFirst(path);
    }

    /** 菜单树形下拉（角色授权用） */
    public List<TreeSelect> buildMenuTreeSelect() {
        List<SysMenu> menus = this.list();
        List<SysMenu> tree = buildMenuTree(menus);
        return treeSelectConvert(tree);
    }

    private List<TreeSelect> treeSelectConvert(List<SysMenu> menus) {
        List<TreeSelect> list = new ArrayList<>();
        for (SysMenu m : menus) {
            TreeSelect t = new TreeSelect(m.getId(), m.getMenuName(), m.getParentId());
            if (m.getChildren() != null && !m.getChildren().isEmpty()) {
                t.setChildren(treeSelectConvert(m.getChildren()));
            }
            list.add(t);
        }
        return list;
    }

    /** 用户权限标识集合 */
    public Set<String> selectPermsByUserId(Long userId) {
        List<String> perms = baseMapper.selectPermsByUserId(userId);
        return perms == null ? new HashSet<>() : new HashSet<>(perms);
    }

    public SysMenu selectMenuById(Long id) {
        return this.getById(id);
    }

    public int insertMenu(SysMenu menu) {
        return baseMapper.insert(menu);
    }

    public int updateMenu(SysMenu menu) {
        return baseMapper.updateById(menu);
    }

    public int deleteMenuById(Long id) {
        long childCount = this.count(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, id));
        if (childCount > 0) {
            throw new BusinessException("存在子菜单，不允许删除");
        }
        int assigned = roleMenuMapper.countRoleMenuByMenuId(id);
        if (assigned > 0) {
            throw new BusinessException("菜单已分配给角色，不允许删除");
        }
        return baseMapper.deleteById(id);
    }

    /** 角色已分配的菜单 ID（角色编辑回显） */
    public List<Long> selectMenuListByRoleId(Long roleId) {
        return roleMenuMapper.selectMenuIdsByRoleId(roleId);
    }
}