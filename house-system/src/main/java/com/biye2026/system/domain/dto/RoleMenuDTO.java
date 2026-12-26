package com.biye2026.system.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 角色-菜单授权请求体。
 */
@Data
public class RoleMenuDTO {

    @NotNull(message = "角色ID不能为空")
    private Long roleId;

    /** 菜单 ID 数组 */
    private Long[] menuIds;
}