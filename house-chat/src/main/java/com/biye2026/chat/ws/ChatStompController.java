package com.biye2026.chat.ws;

import com.biye2026.chat.config.ChatHandshakeInterceptor;
import com.biye2026.chat.domain.dto.MessageRecallDto;
import com.biye2026.chat.domain.dto.MessageSendDto;
import com.biye2026.chat.service.ChatService;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.security.domain.LoginUser;
import com.biye2026.security.token.TokenService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;

import java.util.Map;

/**
 * STOMP 消息端点：/app/chat.send、/app/chat.recall。
 *
 * 权限与强制策略（决策 #10「令牌失效即断连」的服务端强制部分）：
 * - STOMP 处理线程无 SecurityContext，基础身份取自握手阶段存入 sessionAttributes 的 LoginUser；
 * - 发送/撤回前对握手令牌做【服务端重校验】：经 TokenService 确认缓存中仍是该令牌
 *   （未命中或令牌不一致 = 已被顶替/登出/改密/停用），不一致即拒绝处理。
 *   由此堵住「被顶替者经旧 STOMP 连接继续发消息」的强制缺口——发送侧的失效拒绝不依赖客户端配合。
 * - 与之配套，REST 通道（/chat/message/send、/chat/message/recall）走 Spring Security，
 *   令牌失效自然 401，二者共用 ChatService 同一套校验与落库逻辑。
 */
@Controller
public class ChatStompController {

    private final ChatService chatService;
    private final TokenService tokenService;

    public ChatStompController(ChatService chatService, TokenService tokenService) {
        this.chatService = chatService;
        this.tokenService = tokenService;
    }

    @MessageMapping("/chat.send")
    public void send(@Payload MessageSendDto dto, SimpMessageHeaderAccessor headerAccessor) {
        chatService.sendMessage(requireValidatedLoginUser(headerAccessor), dto);
    }

    @MessageMapping("/chat.recall")
    public void recall(@Payload MessageRecallDto dto, SimpMessageHeaderAccessor headerAccessor) {
        chatService.recallMessage(requireValidatedLoginUser(headerAccessor), dto);
    }

    /**
     * 取握手登录态并做令牌重校验。
     * 返回缓存中最新的 LoginUser（角色/资料变更即时生效）；令牌已失效则拒绝。
     */
    private LoginUser requireValidatedLoginUser(SimpMessageHeaderAccessor accessor) {
        Map<String, Object> attributes = accessor.getSessionAttributes();
        Object user = attributes == null ? null : attributes.get(ChatHandshakeInterceptor.LOGIN_USER_ATTRIBUTE);
        if (!(user instanceof LoginUser)) {
            throw new BusinessException("WebSocket 未认证");
        }
        // 服务端强制：握手令牌必须仍与缓存一致，否则视为已失效（被顶替/登出/改密/停用）
        Object token = attributes == null ? null : attributes.get(ChatHandshakeInterceptor.TOKEN_ATTRIBUTE);
        LoginUser current = (token instanceof String t) ? tokenService.getLoginUser(t) : null;
        if (current == null) {
            throw new BusinessException("令牌已失效，请重新登录后重连");
        }
        return current;
    }
}