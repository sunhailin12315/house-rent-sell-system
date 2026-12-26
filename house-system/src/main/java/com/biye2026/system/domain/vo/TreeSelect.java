package com.biye2026.system.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * 树形下拉选择对象（角色-菜单授权树、菜单管理树等）。
 */
@Data
public class TreeSelect {

    private Long id;
    private String label;
    private Long parentId;
    private List<TreeSelect> children;

    public TreeSelect() {
    }

    public TreeSelect(Long id, String label, Long parentId) {
        this.id = id;
        this.label = label;
        this.parentId = parentId;
    }
}