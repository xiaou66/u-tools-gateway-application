package com.ai.gateway.starter.web.configure;

import com.ai.gateway.starter.web.ConditionalOnWeb;
import com.ai.gateway.starter.web.auth.DevTestSaTokenAutoLoginInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.core.Ordered;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;
import java.util.List;

/**
 * Web MVC 配置。
 *
 */
@Conditional(ConditionalOnWeb.class)
@Slf4j
public class WebMvcConfigurationWrapper {
    /**
     * Spring MVC 请求拦截器。
     *
     * @return WebMvcConfigurer
     */
    @Bean("defaultMvcConfigure")
    public WebMvcConfigurer defaultMvcConfigure(WebProperties webProperties,
                                                ObjectProvider<DevTestSaTokenAutoLoginInterceptor> testTokenInterceptor) {
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(InterceptorRegistry registry) {
                testTokenInterceptor.ifAvailable(interceptor ->
                        registry.addInterceptor(interceptor)
                                .addPathPatterns("/**")
                                .order(Ordered.HIGHEST_PRECEDENCE));
            }

            /**
             * 添加前缀路由匹配。
             *
             * @param configurer 路径匹配配置
             */
            @Override
            public void configurePathMatch(PathMatchConfigurer configurer) {
                configurePathMatch(configurer, webProperties.getAdminApi());
                configurePathMatch(configurer, webProperties.getAppApi());
            }

            /**
             * 设置 API 前缀，仅匹配 controller 包下的接口。
             *
             * @param configurer 配置
             * @param api        API 配置
             */
            private void configurePathMatch(PathMatchConfigurer configurer, WebProperties.Api api) {
                AntPathMatcher antPathMatcher = new AntPathMatcher(".");
                List<String> controllerList = Arrays.asList(api.getController().split("\\|"));
                configurer.addPathPrefix(api.getPrefix(), (clazz) -> clazz.isAnnotationPresent(RestController.class)
                        && controllerList.stream().anyMatch(controller -> antPathMatcher.match(controller, clazz.getPackage().getName()))); // 仅匹配 controller 包，避免影响普通 Bean。
            }
        };
    }

}
