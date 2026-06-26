package com.ai.gateway.starter.redis.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @date 2024/2/4
 */
@ConfigurationProperties("ai-gateway.cache")
@Data
public class RedisCacheProperties {
    /**
     * {@link #redisScanBatchSize} 默认值
     */
    public static final Integer REDIS_SCAN_BATCH_SIZE_DEFAULT = 30;

    /**
     * redis scan 一次返回数量
     */
    private Integer redisScanBatchSize = REDIS_SCAN_BATCH_SIZE_DEFAULT;
}
