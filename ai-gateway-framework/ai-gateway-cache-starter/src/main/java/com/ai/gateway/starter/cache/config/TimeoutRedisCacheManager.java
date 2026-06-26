package com.ai.gateway.starter.cache.config;

import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Locale;

/**
 * 支持在缓存名中声明 TTL 的 Redis CacheManager。
 *
 * <p>缓存名格式为 {@code CACHE_NAME#1h}，用于让字典等基础数据在不新增配置项的情况下声明过期时间。
 */
public class TimeoutRedisCacheManager extends RedisCacheManager {
    private static final String TTL_SPLIT = "#";

    public TimeoutRedisCacheManager(RedisCacheWriter cacheWriter, RedisCacheConfiguration defaultCacheConfiguration) {
        super(cacheWriter, defaultCacheConfiguration);
    }

    /**
     * 解析缓存名中的 TTL 后缀，供测试和缓存创建逻辑复用。
     */
    static Duration parseDuration(String ttlStr) {
        String timeUnit = ttlStr.substring(ttlStr.length() - 1).toLowerCase(Locale.ROOT);
        if (!timeUnit.matches("[dhms\\d]")) {
            throw new IllegalArgumentException("ttl 时间单位不合法：[" + ttlStr + "]");
        }
        return switch (timeUnit) {
            case "d" -> Duration.ofDays(removeDurationSuffix(ttlStr));
            case "h" -> Duration.ofHours(removeDurationSuffix(ttlStr));
            case "m" -> Duration.ofMinutes(removeDurationSuffix(ttlStr));
            case "s" -> Duration.ofSeconds(removeDurationSuffix(ttlStr));
            default -> Duration.ofSeconds(Long.parseLong(ttlStr));
        };
    }

    /**
     * 创建 Redis 缓存时识别缓存名中的 TTL 后缀，并覆盖默认过期时间。
     */
    @Override
    protected RedisCache createRedisCache(String name, RedisCacheConfiguration cacheConfig) {
        if (!StringUtils.hasText(name) || !name.contains(TTL_SPLIT) || cacheConfig == null) {
            return super.createRedisCache(name, cacheConfig);
        }
        String ttlPart = name.substring(name.indexOf(TTL_SPLIT) + 1);
        if (ttlPart.contains(":")) {
            ttlPart = ttlPart.substring(0, ttlPart.indexOf(":"));
        }
        return super.createRedisCache(name, cacheConfig.entryTtl(parseDuration(ttlPart)));
    }

    private static Long removeDurationSuffix(String ttlStr) {
        return Long.parseLong(ttlStr.substring(0, ttlStr.length() - 1));
    }
}
