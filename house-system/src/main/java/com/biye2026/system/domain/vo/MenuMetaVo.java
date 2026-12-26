package com.biye2026.system.domain.vo;

import lombok.Data;

/**
 * 路由 meta 信息。
 */
@Data
public class MenuMetaVo {

    private String title;
    private String icon;
    private Boolean noCache = false;

    public MenuMetaVo() {
    }

    public MenuMetaVo(String title, String icon) {
        this.title = title;
        this.icon = icon;
    }
}