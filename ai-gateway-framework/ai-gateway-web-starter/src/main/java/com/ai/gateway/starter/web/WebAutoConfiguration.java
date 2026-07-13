package com.ai.gateway.starter.web;


import com.ai.gateway.starter.web.auth.DevTestSaTokenAutoLoginInterceptor;
import com.ai.gateway.starter.web.auth.DevTestSaTokenProperties;
import com.ai.gateway.starter.web.auth.DevTestTokenParser;
import com.ai.gateway.starter.web.auth.SystemAuthenticationAccessPolicy;
import com.ai.gateway.starter.web.auth.SystemAuthenticationInterceptor;
import com.ai.gateway.starter.web.configure.WebMvcConfigurationWrapper;
import com.ai.gateway.starter.web.configure.WebProperties;
import com.ai.gateway.starter.web.encrypt.EncryptResponseBodyAdvice;
import com.ai.gateway.starter.web.handler.GlobalExceptionHandler;
import com.ai.gateway.starter.web.util.SpringUtils;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.web.client.RestTemplate;

/**
 * Web 自动配置。
 *
 */
@AutoConfiguration
@Import({WebMvcConfigurationWrapper.class, SpringUtils.class})
@EnableConfigurationProperties({WebProperties.class, DevTestSaTokenProperties.class})
@Slf4j
public class WebAutoConfiguration {
    @PostConstruct
    public void init() {
        log.info("[starter]: WebAutoConfiguration init");
    }

    @Bean
    public GlobalExceptionHandler globalExceptionHandler() {
        return new GlobalExceptionHandler();
    }

    @Bean
    @ConditionalOnMissingBean(EncryptResponseBodyAdvice.class)
    public EncryptResponseBodyAdvice encryptResponseBodyAdvice() {
        return new EncryptResponseBodyAdvice();
    }

    @Bean
    @ConditionalOnMissingBean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Bean
    @ConditionalOnMissingBean
    public DevTestTokenParser devTestTokenParser() {
        return new DevTestTokenParser();
    }

    @Bean
    @ConditionalOnMissingBean
    public DevTestSaTokenAutoLoginInterceptor devTestSaTokenAutoLoginInterceptor(
            DevTestSaTokenProperties properties,
            DevTestTokenParser parser,
            @Value("${spring.profiles.active:}") String activeProfile) {
        return new DevTestSaTokenAutoLoginInterceptor(properties, parser, activeProfile);
    }

    /** 系统身份模块存在时启用管理端默认登录门禁。 */
    @Bean
    @ConditionalOnBean(SystemAuthenticationAccessPolicy.class)
    public SystemAuthenticationInterceptor systemAuthenticationInterceptor(
            SystemAuthenticationAccessPolicy accessPolicy) {
        return new SystemAuthenticationInterceptor(accessPolicy);
    }
}
