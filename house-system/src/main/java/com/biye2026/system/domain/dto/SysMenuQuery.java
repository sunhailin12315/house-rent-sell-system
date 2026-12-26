package com.biye2026.system.domain.dto;

import lombok.Data;

/**
 * 菜单查询条件。
 */
@Data
public class SysMenuQuery {

    private String menuName;
    private String status;
    private String visible;
}