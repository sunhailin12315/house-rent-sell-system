package com.biye2026.admin.config;

import com.biye2026.common.cache.CacheService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 基于 Redis 的缓存实现（对应论文中 RedisTemplate 缓存用户信息的设计）。
 * house.cache.provider=redis 时启用，替代 CaffeineCacheService；
 * TokenService 等业务代码面向 CacheService 抽象，无需改动。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "house.cache.provider", havingValue = "redis")
public class RedisCacheService implements CacheService {

    private final RedisTemplate<String, Object> redisTemplate;

    public RedisCacheService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
        log.info("Redis 缓存初始化：host 配置见 spring.data.redis.*");
    }

    @Override
    public void set(String key, Object value) {
        if (key == null || value == null) {
            return;
        }
        redisTemplate.opsForValue().set(key, value);
    }

    @Override
    public void set(String key, Object value, long timeout, TimeUnit unit) {
        if (key == null || value == null) {
            return;
        }
        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }

    @Override
    public <T> T get(String key, Class<T> clazz) {
        Object obj = get(key);
        if (obj == null) {
            return null;
        }
        return clazz.isInstance(obj) ? clazz.cast(obj) : null;
    }

    @Override
    public Object get(String key) {
        if (key == null) {
            return null;
        }
        return redisTemplate.opsForValue().get(key);
    }

    @Override
    public boolean hasKey(String key) {
        return key != null && Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    @Override
    public void delete(String key) {
        if (key != null) {
            redisTemplate.delete(key);
        }
    }
}