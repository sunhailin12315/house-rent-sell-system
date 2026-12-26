package com.biye2026.system.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * 前端路由对象（/getRouters 返回，供侧边栏与动态路由使用）。
 */
@Data
public class RouterVo {

    /** 路由名称（唯一） */
    private String name;
    /** 路由地址 */
    private String path;
    /** 组件路径（前端映射键；目录为 null 或 Layout） */
    private String component;
    /** 是否隐藏 */
    private Boolean hidden = false;
    /** 重定向（目录用 noRedirect 表示无默认跳转） */
    private String redirect;
    /** 是否显示父级菜单（即使只有一个子项） */
    private Boolean alwaysShow = false;
    /** meta 信息 */
    private MenuMetaVo meta;
    /** 子路由 */
    private List<RouterVo> children;
}