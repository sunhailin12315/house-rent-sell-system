package com.biye2026.security.token;

import cn.hutool.core.util.StrUtil;
import com.biye2026.common.cache.CacheService;
import com.biye2026.common.constant.Constants;
import com.biye2026.common.event.UserInvalidatedEvent;
import com.biye2026.security.config.JwtProperties;
import com.biye2026.security.domain.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 令牌服务：登录生成令牌并缓存 LoginUser；请求解析令牌并还原 LoginUser；
 * 登出 / 改密时删除缓存实现失效。
 * 对应论文 "Redis 缓存用户信息、登出/改密删缓存" 的设计，用 CacheService 抽象承载。
 */
@Component
public class TokenService {

    private final JwtTokenProvider jwtTokenProvider;
    private final CacheService cacheService;
    private final JwtProperties jwtProperties;
    private final ApplicationEventPublisher eventPublisher;

    public TokenService(JwtTokenProvider jwtTokenProvider,
                        CacheService cacheService,
                        JwtProperties jwtProperties,
                        ApplicationEventPublisher eventPublisher) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.cacheService = cacheService;
        this.jwtProperties = jwtProperties;
        this.eventPublisher = eventPublisher;
    }

    private String cacheKey(String username) {
        return Constants.LOGIN_TOKEN_KEY + username;
    }

    /** 登录：生成令牌 + 缓存 LoginUser */
    public String createToken(LoginUser loginUser) {
        String token = jwtTokenProvider.createToken(loginUser.getUsername(), loginUser.getUserId());
        loginUser.setToken(token);
        loginUser.setLoginTime(System.currentTimeMillis());
        cacheService.set(cacheKey(loginUser.getUsername()), loginUser,
                jwtProperties.getExpire(), TimeUnit.MINUTES);
        return token;
    }

    /** 从请求解析 LoginUser；令牌无效或缓存未命中（已登出/已失效）返回 null */
    public LoginUser getLoginUser(HttpServletRequest request) {
        return getLoginUser(resolveToken(request));
    }

    /** 从令牌解析 LoginUser（供 WebSocket 握手拦截器使用；令牌无效或缓存未命中返回 null） */
    public LoginUser getLoginUser(String token) {
        if (StrUtil.isBlank(token)) {
            return null;
        }
        String username;
        try {
            username = jwtTokenProvider.getUsername(token);
        } catch (Exception e) {
            return null;
        }
        if (StrUtil.isBlank(username)) {
            return null;
        }
        Object cached = cacheService.get(cacheKey(username));
        if (cached instanceof LoginUser cachedUser) {
            // 令牌必须与缓存一致，否则视为已登出/被顶替
            return token.equals(cachedUser.getToken()) ? cachedUser : null;
        }
        // 缓存未命中 = 未登录/已登出：不回源数据库（否则登出后的令牌会被"复活"）。
        // Redis 为持久缓存，应用重启不丢失；切回 caffeine 时重启需重新登录，属预期行为。
        return null;
    }

    /** 登出 / 改密：删除缓存使其失效，并发布事件关闭该用户全部 WebSocket 连接 */
    public void deleteLoginUser(String username) {
        if (StrUtil.isNotBlank(username)) {
            cacheService.delete(cacheKey(username));
            eventPublisher.publishEvent(new UserInvalidatedEvent(username));
        }
    }

    /** 从请求头提取令牌 */
    public String resolveToken(HttpServletRequest request) {
        String bearer = request.getHeader(jwtProperties.getHeader());
        if (StrUtil.isBlank(bearer)) {
            return null;
        }
        String prefix = jwtProperties.getPrefix();
        if (StrUtil.isNotBlank(prefix) && bearer.startsWith(prefix)) {
            return bearer.substring(prefix.length()).trim();
        }
        return bearer.trim();
    }
}