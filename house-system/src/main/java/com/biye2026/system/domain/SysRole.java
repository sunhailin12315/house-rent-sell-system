package com.biye2026.system.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.biye2026.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色实体。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role")
public class SysRole extends BaseEntity {

    @TableId(value = "id")
    private Long id;

    /** 角色名称 */
    private String name;

    /** 角色标识：ADMIN/AGENT/MEMBER */
    private String roleKey;

    /** 显示顺序 */
    private Integer roleSort;

    /** 数据范围：1全部 2自定 3本人（预留） */
    private String dataScope;

    /** 状态：0正常 1停用 */
    private Integer status;

    /** 角色描述 */
    private String description;
}