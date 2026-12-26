package com.biye2026.common.cache;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Cache;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 基于 Caffeine 的内存缓存实现（默认）。
 * 通过 house.cache.* 配置过期天数与最大容量；
 * house.cache.provider=redis 时本实现不装配，改用 RedisCacheService（house-admin 模块）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "house.cache.provider", havingValue = "caffeine", matchIfMissing = true)
public class CaffeineCacheService implements CacheService {

    private final Cache<String, Object> cache;

    public CaffeineCacheService(
            @Value("${house.cache.expire-days:7}") long expireDays,
            @Value("${house.cache.max-size:20000}") long maxSize) {
        this.cache = Caffeine.newBuilder()
                .maximumSize(maxSize)
                .expireAfterWrite(expireDays, TimeUnit.DAYS)
                .build();
        log.info("Caffeine 缓存初始化：expireDays={}, maxSize={}", expireDays, maxSize);
    }

    @Override
    public void set(String key, Object value) {
        if (key == null || value == null) {
            return;
        }
        cache.put(key, value);
    }

    @Override
    public void set(String key, Object value, long timeout, TimeUnit unit) {
        if (key == null || value == null) {
            return;
        }
        // Caffeine 为整存过期策略，这里以单条目过期近似处理：到期后由后台清除。
        cache.put(key, new ExpirableObject(value, System.currentTimeMillis() + unit.toMillis(timeout)));
    }

    @Override
    public <T> T get(String key, Class<T> clazz) {
        Object obj = get(key);
        if (obj == null) {
            return null;
        }
        if (obj instanceof ExpirableObject eo) {
            obj = eo.value;
        }
        return clazz.isInstance(obj) ? clazz.cast(obj) : null;
    }

    @Override
    public Object get(String key) {
        if (key == null) {
            return null;
        }
        Object obj = cache.getIfPresent(key);
        if (obj instanceof ExpirableObject eo) {
            if (eo.expireAt < System.currentTimeMillis()) {
                cache.invalidate(key);
                return null;
            }
            return eo.value;
        }
        return obj;
    }

    @Override
    public boolean hasKey(String key) {
        return get(key) != null;
    }

    @Override
    public void delete(String key) {
        if (key != null) {
            cache.invalidate(key);
        }
    }

    /** 内部包装：携带过期时间的对象 */
    private static class ExpirableObject {
        final Object value;
        final long expireAt;

        ExpirableObject(Object value, long expireAt) {
            this.value = value;
            this.expireAt = expireAt;
        }
    }
}