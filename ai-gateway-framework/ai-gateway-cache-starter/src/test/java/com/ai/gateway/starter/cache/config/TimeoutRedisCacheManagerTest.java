package com.ai.gateway.starter.cache.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Redis 缓存管理器测试，确保缓存名中的 TTL 后缀能被稳定解析。
 */
class TimeoutRedisCacheManagerTest {
    /**
     * 带单位的 TTL 后缀用于让业务缓存声明自己的过期时间。
     */
    @Test
    void parseDurationShouldSupportReadableSuffix() {
        assertEquals(Duration.ofHours(1), TimeoutRedisCacheManager.parseDuration("1h"));
        assertEquals(Duration.ofMinutes(30), TimeoutRedisCacheManager.parseDuration("30m"));
        assertEquals(Duration.ofSeconds(15), TimeoutRedisCacheManager.parseDuration("15s"));
        assertEquals(Duration.ofDays(2), TimeoutRedisCacheManager.parseDuration("2d"));
    }

    /**
     * 无单位时按秒处理，兼容短 TTL 缓存名。
     */
    @Test
    void parseDurationShouldTreatPlainNumberAsSeconds() {
        assertEquals(Duration.ofSeconds(60), TimeoutRedisCacheManager.parseDuration("60"));
    }

    /**
     * 非法单位必须快速失败，避免错误缓存名导致过期时间不可预期。
     */
    @Test
    void parseDurationShouldRejectInvalidSuffix() {
        assertThrows(IllegalArgumentException.class, () -> TimeoutRedisCacheManager.parseDuration("1x"));
    }
}
