package com.biye2026.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.biye2026.system.domain.SysUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 Mapper。基础 CRUD 由 BaseMapper 提供（自动套用 del_flag 逻辑删除）；
 * 按用户名查询用 QueryWrapper（逻辑删除自动生效），无需自定义 SQL。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}