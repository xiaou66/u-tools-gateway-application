package com.ai.gateway.starter.redis.core;

import com.ai.gateway.framework.common.util.str.StrPool;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Locale;

/**
 * @date 2024/2/5
 */
public class TimeoutRedisCacheManager extends RedisCacheManager {

    private static final String SPLIT = StrPool.HASHTAG;


    public TimeoutRedisCacheManager(RedisCacheWriter cacheWriter, RedisCacheConfiguration defaultCacheConfiguration) {
        super(cacheWriter, defaultCacheConfiguration);
    }


    @Override
    @SuppressWarnings("NullableProblems")
    protected RedisCache createRedisCache(String name, RedisCacheConfiguration cacheConfig) {
        if(ObjectUtils.isEmpty(name)) {
            return super.createRedisCache(name, cacheConfig);
        }

        String[] names = StringUtils.split(name, SPLIT);
        if (ObjectUtils.isEmpty(names) || names.length != 2) {
            return super.createRedisCache(name, cacheConfig);
        }

        if (cacheConfig != null) {
            // 移除 # 后面的 : 以及后面的内容，避免影响解析
            String parseTime = name.replaceAll(":.*", "");
            Duration duration = parseDuration(parseTime);
            cacheConfig = cacheConfig.entryTtl(duration);
        }

        return super.createRedisCache(name, cacheConfig);
    }

    /**
     * 解析过期时间 Duration
     *
     * @param ttlStr 过期时间字符串
     * @return 过期时间 Duration
     */
    private Duration parseDuration(String ttlStr) {
        // 12h
        String timeUnit = ttlStr.substring(ttlStr.length() - 1).toLowerCase(Locale.ROOT);

        // 判断时间单位是否合法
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
     * 移除多余的后缀，返回具体的时间
     *
     * @param ttlStr 过期时间字符串
     * @return 时间
     */
    private Long removeDurationSuffix(String ttlStr) {
        return Long.parseLong(ttlStr.substring(0, ttlStr.length() - 1));
    }

}
