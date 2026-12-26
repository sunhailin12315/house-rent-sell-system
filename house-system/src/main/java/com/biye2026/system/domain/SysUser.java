package com.biye2026.system.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.biye2026.common.core.domain.BaseEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 用户实体（补齐论文用户表缺失的 username/password/nickname，剔除脚手架无关字段）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    @TableId(value = "id")
    private Long id;

    /** 用户名（登录账号） */
    private String username;

    /** 密码（BCrypt 密文），不返回前端 */
    @JsonIgnore
    private String password;

    /** 昵称 */
    private String nickname;

    /** 头像 */
    private String avatar;

    /** 手机号 */
    private String mobile;

    /** 邮箱 */
    private String email;

    /** 性别：0未知 1男 2女 */
    private Integer gender;

    /** 用户类型：ADMIN/AGENT/MEMBER */
    private String userType;

    /** 状态：0正常 1停用 */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 拥有的角色（非数据库字段） */
    @TableField(exist = false)
    private List<SysRole> roles;

    /** 角色 ID 数组（新增/修改用户时传入，非数据库字段） */
    @TableField(exist = false)
    private Long[] roleIds;
}