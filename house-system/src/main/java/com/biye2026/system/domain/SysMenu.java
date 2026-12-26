package com.biye2026.system.domain;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 菜单/权限实体（统一菜单与权限，树形；对应论文"权限绑定菜单"）。
 * 无 del_flag（菜单用 status/visible 控制，硬删除或停用）。
 */
@Data
@TableName("sys_menu")
public class SysMenu {

    @TableId(value = "id")
    private Long id;

    /** 菜单名称 */
    private String menuName;

    /** 父菜单 ID，0 为根 */
    private Long parentId;

    /** 显示顺序 */
    private Integer orderNum;

    /** 路由地址 */
    private String path;

    /** 组件路径（前端映射键） */
    private String component;

    /** 类型：M目录 C菜单 F按钮 */
    private String menuType;

    /** 显示状态：0显示 1隐藏 */
    private String visible;

    /** 菜单状态：0正常 1停用 */
    private String status;

    /** 权限标识，如 system:user:list */
    private String perms;

    /** 图标 */
    private String icon;

    /** 备注 */
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private String createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 子菜单（非数据库字段，构树用） */
    @TableField(exist = false)
    private List<SysMenu> children = new ArrayList<>();
}