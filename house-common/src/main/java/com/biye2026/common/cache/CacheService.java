package com.biye2026.common.cache;

import java.util.concurrent.TimeUnit;

/**
 * 缓存抽象（对应论文中的 RedisTemplate 用法）。
 * 起步使用 Caffeine 内存实现；后续接入 Redis 时只需新增一个实现类并切换，
 * 业务代码（登录缓存、改密删缓存）无需改动。
 */
public interface CacheService {

    /** 永久写入（由实现类决定默认过期策略） */
    void set(String key, Object value);

    /** 带过期时间写入 */
    void set(String key, Object value, long timeout, TimeUnit unit);

    /** 读取并转型 */
    <T> T get(String key, Class<T> clazz);

    /** 读取原始对象 */
    Object get(String key);

    /** 是否存在 */
    boolean hasKey(String key);

    /** 删除（对应论文改密/登出时 redisTemplate.delete(REDIS_PRE_ + username)） */
    void delete(String key);
}