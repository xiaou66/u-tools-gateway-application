package com.ai.gateway.starter.cache;

import com.ai.gateway.starter.cache.config.CacheRedisProperties;
import com.ai.gateway.starter.cache.config.TimeoutRedisCacheManager;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.cache.CacheProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.cache.BatchStrategies;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.util.StringUtils;

import java.util.Objects;

/**
 * 项目统一缓存自动配置，负责将 Spring Cache 接入 Redis。
 */
@EnableCaching
@AutoConfiguration
@ConditionalOnClass(RedisCacheManager.class)
@EnableConfigurationProperties({CacheProperties.class, CacheRedisProperties.class})
public class CacheAutoConfiguration {
    private static final String KEY_SEPARATOR = ":";

    /**
     * Redis 缓存配置统一使用 JSON 序列化，避免业务模块直接依赖 RedisTemplate。
     */
    @Bean
    @Primary
    @ConditionalOnMissingBean
    public RedisCacheConfiguration redisCacheConfiguration(CacheProperties cacheProperties) {
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new GenericJackson2JsonRedisSerializer()));
        CacheProperties.Redis redis = cacheProperties.getRedis();
        if (StringUtils.hasText(redis.getKeyPrefix())) {
            String prefix = redis.getKeyPrefix().endsWith(KEY_SEPARATOR)
                    ? redis.getKeyPrefix()
                    : redis.getKeyPrefix() + KEY_SEPARATOR;
            config = config.computePrefixWith(cacheName -> prefix + cacheName + KEY_SEPARATOR);
        }
        if (redis.getTimeToLive() != null) {
            config = config.entryTtl(redis.getTimeToLive());
        }
        if (!redis.isCacheNullValues()) {
            config = config.disableCachingNullValues();
        }
        if (!redis.isUseKeyPrefix()) {
            config = config.disableKeyPrefix();
        }
        return config;
    }

    /**
     * 使用 scan 清理缓存，降低大 key 空间下执行删除时阻塞 Redis 的风险。
     */
    @Bean
    @ConditionalOnMissingBean
    public RedisCacheManager redisCacheManager(RedisConnectionFactory connectionFactory,
                                               RedisCacheConfiguration redisCacheConfiguration,
                                               CacheRedisProperties cacheRedisProperties) {
        RedisCacheWriter cacheWriter = RedisCacheWriter.nonLockingRedisCacheWriter(
                Objects.requireNonNull(connectionFactory),
                BatchStrategies.scan(cacheRedisProperties.getRedisScanBatchSize()));
        return new TimeoutRedisCacheManager(cacheWriter, redisCacheConfiguration);
    }
}
