package com.ai.gateway.starter.cache.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 缓存 Redis 配置属性，集中管理 Spring Cache 访问 Redis 时的扫描参数。
 */
@ConfigurationProperties("ai-gateway.cache")
public class CacheRedisProperties {
    /**
     * Redis scan 单批数量，避免清理缓存时一次性阻塞 Redis。
     */
    private Integer redisScanBatchSize = 30;

    public Integer getRedisScanBatchSize() {
        return redisScanBatchSize;
    }

    public void setRedisScanBatchSize(Integer redisScanBatchSize) {
        this.redisScanBatchSize = redisScanBatchSize;
    }
}
