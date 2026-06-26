package com.ai.gateway.starter.redis.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Field;
import java.util.Objects;

/**
 * redis 配置类
 * @date 2024/2/4
 */
@Configuration
public class RedisConfiguration {

    /**
     * 创建 RedisTemplate Bean，使用 JSON 序列化方式
     */
    @Bean
    @ConditionalOnBean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setKeySerializer(RedisSerializer.string());
        template.setHashKeySerializer(RedisSerializer.string());
        template.setValueSerializer(buildRedisSerializer());
        template.setHashValueSerializer(buildRedisSerializer());
        return template;
    }


    /**
     * 配置 redis 序列化方式 <br/>
     * 在 {@link RedisTemplate} 中使用 JSON 序列化方式　<br/>
     * 因为在　{@link GenericJackson2JsonRedisSerializer} 中的 mapper 是私有的，所以这里需要通过反射的方式注册时间模块
     */
    public static RedisSerializer<Object> buildRedisSerializer() {
        RedisSerializer<Object> json = RedisSerializer.json();
        Field mapper = ReflectionUtils.findField(ObjectMapper.class, "mapper");
        if (Objects.nonNull(mapper)
                && ReflectionUtils.getField(mapper, json) instanceof ObjectMapper objectMapper) {
            objectMapper.registerModule(new JavaTimeModule());
        }
        return json;
    }


}
