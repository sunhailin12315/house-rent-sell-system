package com.biye2026.common.event;

import lombok.Getter;

/**
 * 登录令牌失效事件：由 TokenService.deleteLoginUser 发布，
 * 聊天模块监听后关闭该用户全部 WebSocket 连接（顶替/登出/停用/改密等场景统一覆盖）。
 */
@Getter
public class UserInvalidatedEvent {

    /** 失效用户的登录账号 */
    private final String username;

    public UserInvalidatedEvent(String username) {
        this.username = username;
    }
}
