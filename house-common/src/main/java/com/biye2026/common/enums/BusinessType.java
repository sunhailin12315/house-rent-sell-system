package com.biye2026.common.enums;

import lombok.Getter;

/**
 * 操作日志业务类型（对应论文 @SystemLog 的 type/doType 语义，做了现代化精简）。
 */
@Getter
public enum BusinessType {

    OTHER("其它"),
    INSERT("新增"),
    UPDATE("修改"),
    DELETE("删除"),
    GRANT("权限授权"),
    EXPORT("导出"),
    IMPORT("导入"),
    AUDIT("审核"),
    PAY("支付"),
    LOGIN("登录"),
    LOGOUT("登出"),
    REGISTER("注册"),
    UPDATE_PWD("修改密码"),
    RESET_PWD("重置密码");

    private final String label;

    BusinessType(String label) {
        this.label = label;
    }
}