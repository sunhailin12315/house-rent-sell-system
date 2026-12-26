package com.biye2026.common.constant;

/**
 * 全局常量。
 */
public class Constants {

    /** 认证请求头 */
    public static final String TOKEN_HEADER = "Authorization";
    /** Token 前缀 */
    public static final String TOKEN_PREFIX = "Bearer ";
    /** 登录令牌缓存键前缀（对应论文 REDIS_PRE_ + username） */
    public static final String LOGIN_TOKEN_KEY = "house:auth:token:";
    /** 通用缓存键前缀 */
    public static final String CACHE_PRE = "house:";

    /** 超级管理员权限通配符 */
    public static final String ALL_PERMISSION = "*:*:*";
    /** 超级管理员角色标识 */
    public static final String ADMIN_ROLE_KEY = "ADMIN";

    /** 菜单根节点 ID */
    public static final Long MENU_ROOT_ID = 0L;

    /** 状态：正常 / 停用 */
    public static final Integer STATUS_NORMAL = 0;
    public static final Integer STATUS_DISABLE = 1;

    /** 逻辑删除：未删除 / 已删除 */
    public static final Integer DEL_FLAG_NO = 0;
    public static final Integer DEL_FLAG_YES = 1;

    private Constants() {
    }
}