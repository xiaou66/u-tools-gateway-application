package com.ai.gateway.starter.redis;

import com.ai.gateway.starter.redis.config.RedisCacheProperties;
import com.ai.gateway.starter.redis.config.RedisConfiguration;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;

/**
 * Redis 自动配置入口，负责把 ai-gateway 的 Redis 序列化和缓存配置接入 Spring Boot 自动配置链路。
 */
@AutoConfiguration
@EnableConfigurationProperties({RedisCacheProperties.class})
@Import({RedisConfiguration.class})
public class RedisAutoConfiguration {

}
