package com.biye2026.chat.registry;

import com.biye2026.common.event.UserInvalidatedEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.user.SimpUser;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 在线连接注册表：按登录账号维护其全部 STOMP 会话（支持多标签页/多端）。
 * 收到 UserInvalidatedEvent（登出/顶替/改密/停用）时向该用户的所有会话推送
 * /user/queue/force-disconnect 消息帧，配合型前端据此即时提示「账号已下线」并断开。
 *
 * 令牌失效的强制力分两层（决策 #10「令牌失效即断连」的可实现部分）：
 * - 发送侧（服务端强制，不依赖客户端）：REST 通道走 Spring Security（令牌失效 401）；
 *   STOMP 通道发送/撤回前重校验握手令牌（见 ChatStompController），失效即拒绝。
 * - 接收侧（断连信号）：本类推送 force-disconnect 消息帧；前端同时兼容 WS close 4001 兜底。
 *
 * 已知限制（框架层面）：Spring 公共 STOMP API 不支持服务端直接关闭底层 socket
 * （SimpSession 不暴露原生 WebSocketSession），故非配合型客户端在被顶替/登出后、
 * 连接自然断开前仍可能收到推送给其本人的消息；发送侧的失效拒绝不受此影响。
 */
@Component
public class ChatSessionRegistry {

    /** 强制断开消息的目标地址（前端需订阅此地址并处理） */
    public static final String FORCE_DISCONNECT_QUEUE = "/queue/force-disconnect";

    @Autowired
    private SimpUserRegistry simpUserRegistry;

    @Autowired
   private SimpMessagingTemplate messagingTemplate;

    @EventListener
    public void onUserInvalidated(UserInvalidatedEvent event) {
        SimpUser user = simpUserRegistry.getUser(event.getUsername());
        if (user == null) {
            return;
        }
        
        // 向该用户的所有会话发送强制断开消息
        Map<String, Object> message = new HashMap<>();
        message.put("reason", "账号已下线");
        message.put("code", 4001);
        
        messagingTemplate.convertAndSendToUser(event.getUsername(), FORCE_DISCONNECT_QUEUE, message);
    }

    /** 仅供诊断：当前在线会话数 */
    public int onlineSessionCount() {
        return simpUserRegistry.getUserCount();
    }
}
