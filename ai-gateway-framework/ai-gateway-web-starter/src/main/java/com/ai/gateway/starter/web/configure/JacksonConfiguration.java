package com.ai.gateway.starter.web.configure;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ai.gateway.framework.common.util.json.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.util.ObjectUtils;

import java.util.List;

/**
 * 给 Jackson 配置一些默认的配置，并设置 web 接口返回数据风格
 * @date 2024/2/4
 */
@Slf4j
public class JacksonConfiguration {
    @Bean
    public ObjectMapper objectMapper(List<ObjectMapper> objectMappers) {
        if (ObjectUtils.isEmpty(objectMappers)) {
            objectMappers.add(new ObjectMapper());
        }
        return JsonUtils.init(objectMappers.get(0));
    }
}
