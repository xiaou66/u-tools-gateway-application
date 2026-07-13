package com.ai.gateway.starter.web.configure;

import com.ai.gateway.starter.web.ConditionalOnWeb;
import com.ai.gateway.starter.web.auth.DevTestSaTokenAutoLoginInterceptor;
import com.ai.gateway.starter.web.auth.SystemAuthenticationInterceptor;
import cn.dev33.satoken.interceptor.SaInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.core.Ordered;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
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
                                                ObjectProvider<DevTestSaTokenAutoLoginInterceptor> testTokenInterceptor,
                                                ObjectProvider<SystemAuthenticationInterceptor> authenticationInterceptor) {
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(InterceptorRegistry registry) {
                testTokenInterceptor.ifAvailable(interceptor ->
                        registry.addInterceptor(interceptor)
                                .addPathPatterns("/**")
                                .order(Ordered.HIGHEST_PRECEDENCE));
                authenticationInterceptor.ifAvailable(interceptor ->
                        registry.addInterceptor(interceptor)
                                .addPathPatterns("/admin/**")
                                .order(Ordered.HIGHEST_PRECEDENCE + 1));
                registry.addInterceptor(new SaInterceptor())
                        .addPathPatterns("/**")
                        .order(Ordered.HIGHEST_PRECEDENCE + 2);
            }

            /**
             * 配置浏览器跨域访问规则。
             *
             * <p>前端控制台与后端服务通常运行在不同端口，且请求会携带
             * {@code Authorization} 头，浏览器会先发送 OPTIONS 预检。这里在框架层统一放行，
             * 避免每个业务 Controller 重复声明跨域规则。</p>
             *
             * @param registry CORS 注册器
             */
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                WebProperties.Cors cors = webProperties.getCors();
                if (!cors.isEnabled()) {
                    return;
                }

                registry.addMapping(cors.getPathPattern())
                        .allowedOriginPatterns(split(cors.getAllowedOriginPatterns()))
                        .allowedMethods(split(cors.getAllowedMethods()))
                        .allowedHeaders(split(cors.getAllowedHeaders()))
                        .exposedHeaders(split(cors.getExposedHeaders()))
                        .allowCredentials(cors.isAllowCredentials())
                        .maxAge(cors.getMaxAge());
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

            /**
             * 拆分逗号分隔配置，支持环境变量覆盖多个来源、方法或请求头。
             *
             * @param value 逗号分隔的配置值
             * @return 去除空白后的配置数组
             */
            private String[] split(String value) {
                return Arrays.stream(value.split(","))
                        .map(String::trim)
                        .filter(item -> !item.isEmpty())
                        .toArray(String[]::new);
            }
        };
    }

}
