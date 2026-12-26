package com.biye2026.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.biye2026.system.domain.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 菜单 Mapper。含按用户查询权限标识、菜单树等联表查询。
 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /** 根据用户 ID 查询权限标识集合（去重、非空） */
    @Select("SELECT DISTINCT m.perms FROM sys_menu m " +
            "JOIN sys_role_menu rm ON rm.menu_id = m.id " +
            "JOIN sys_role r ON r.id = rm.role_id AND r.status = 0 AND r.del_flag = 0 " +
            "JOIN sys_user_role ur ON ur.role_id = r.id " +
            "WHERE ur.user_id = #{userId} AND m.status = 0 " +
            "AND m.perms IS NOT NULL AND m.perms <> ''")
    List<String> selectPermsByUserId(Long userId);

    /** 查询全部可见菜单（目录+菜单），用于超管路由树 */
    @Select("SELECT * FROM sys_menu " +
            "WHERE menu_type IN ('M','C') AND visible = '0' AND status = '0' " +
            "ORDER BY parent_id, order_num")
    List<SysMenu> selectMenuTreeAll();

    /** 根据用户 ID 查询其可见菜单（目录+菜单），用于普通用户路由树 */
    @Select("SELECT DISTINCT m.* FROM sys_menu m " +
            "JOIN sys_role_menu rm ON rm.menu_id = m.id " +
            "JOIN sys_role r ON r.id = rm.role_id AND r.status = 0 AND r.del_flag = 0 " +
            "JOIN sys_user_role ur ON ur.role_id = r.id " +
            "WHERE ur.user_id = #{userId} AND m.menu_type IN ('M','C') " +
            "AND m.visible = '0' AND m.status = '0' " +
            "ORDER BY m.parent_id, m.order_num")
    List<SysMenu> selectMenuTreeByUserId(Long userId);
}