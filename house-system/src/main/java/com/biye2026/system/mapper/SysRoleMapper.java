package com.biye2026.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.biye2026.system.domain.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 角色 Mapper。自定义联表查询需显式过滤 del_flag/status。
 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /** 根据用户 ID 查询其正常状态角色 */
    @Select("SELECT r.* FROM sys_role r " +
            "JOIN sys_user_role ur ON ur.role_id = r.id " +
            "WHERE ur.user_id = #{userId} AND r.status = 0 AND r.del_flag = 0")
    List<SysRole> selectRolesByUserId(Long userId);

    /** 校验角色标识唯一（未删除范围内） */
    @Select("SELECT COUNT(1) FROM sys_role WHERE role_key = #{roleKey} AND del_flag = 0")
    int checkRoleKeyUnique(String roleKey);

    /** 校验角色名称唯一（未删除范围内） */
    @Select("SELECT COUNT(1) FROM sys_role WHERE name = #{name} AND del_flag = 0")
    int checkRoleNameUnique(String name);
}