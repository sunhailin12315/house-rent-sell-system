package com.biye2026.chat.config;

import cn.hutool.core.util.StrUtil;
import com.biye2026.security.domain.LoginUser;
import com.biye2026.security.token.TokenService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.socket.server.support.DefaultHandshakeHandler;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Map;

/**
 * WebSocket 握手鉴权拦截器：从查询参数 token 还原 LoginUser，失败直接拒绝握手（401）。
 * SecurityConfig 已放行 /ws/**，真正的鉴权在此完成。
 */
@Component
public class ChatHandshakeInterceptor implements HandshakeInterceptor {

    /** 握手成功后存入 WebSocket attributes 的登录用户键 */
    public static final String LOGIN_USER_ATTRIBUTE = "chat.loginUser";

    /** 握手成功后存入 WebSocket attributes 的原始令牌键（供 STOMP 发送/撤回时重校验令牌是否仍有效） */
    public static final String TOKEN_ATTRIBUTE = "chat.token";

    private final TokenService tokenService;

    public ChatHandshakeInterceptor(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = extractToken(request.getURI().getRawQuery());
        LoginUser loginUser = tokenService.getLoginUser(token);
        if (loginUser == null) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            try {
                response.getBody().write("WebSocket token invalid".getBytes(StandardCharsets.UTF_8));
            } catch (IOException ignored) {
                // 响应体写入失败不影响握手拒绝
            }
            return false;
        }
        attributes.put(LOGIN_USER_ATTRIBUTE, loginUser);
        attributes.put(TOKEN_ATTRIBUTE, token);
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // 无需处理
    }

    /** 从原始查询串提取 token */
    private String extractToken(String rawQuery) {
        if (StrUtil.isBlank(rawQuery)) {
            return null;
        }
        for (String pair : rawQuery.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2 && "token".equals(kv[0])) {
                return URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    /**
     * 握手处理器：以登录账号作为 STOMP principal，
     * 支撑 /user/queue/** 私有队列与 UserDestinationResolver。
     */
    public static class ChatHandshakeHandler extends DefaultHandshakeHandler {

        @Override
        protected Principal determineUser(ServerHttpRequest request, WebSocketHandler wsHandler,
                                          Map<String, Object> attributes) {
            Object loginUser = attributes.get(LOGIN_USER_ATTRIBUTE);
            if (loginUser instanceof LoginUser user) {
                return new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        user, null, user.getAuthorities());
            }
            return null;
        }
    }
}
