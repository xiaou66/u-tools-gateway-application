package com.ai.gateway.starter.web.configure;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 前缀配置，集中约束 app 与 admin 两类接口的统一路径规则。
 *
 * <p>starter 在框架层设置默认值，业务模块只需放入约定包路径即可获得统一 API 前缀。</p>
 */
@ConfigurationProperties(prefix = "ai-gateway.web")
@Validated
@Data
public class WebProperties {
    /**
     * App 端 API 前缀规则，用于给前台接口补齐统一访问路径。
     *
     * @see WebMvcConfigurer#configurePathMatch(PathMatchConfigurer)
     */
    @NotNull(message = "APP API 不能为空")
    private Api appApi = new Api("/app", "com.ai.gateway.**.controller.app");

    /**
     * Admin 端 API 前缀规则，用于给后台管理接口补齐统一访问路径。
     */
    @NotNull(message = "Admin API 不能为空")
    private Api adminApi = new Api("/admin", "com.ai.gateway.**.controller.admin");

    /**
     * 单类 API 前缀匹配规则，供 app 与 admin 两类入口复用。
     */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Validated
    public static class Api {
        /**
         * API 前缀，必须以斜杠开头，避免与已有 Controller 路径拼接时产生歧义。
         */
        @NotEmpty(message = "API 前缀不能为空")
        private String prefix;

        /**
         * Controller 所在包的 Ant 路径规则，用于限定哪些接口需要追加 {@link #prefix}。
         */
        @NotEmpty(message = "Controller 所在包不能为空")
        private String controller;
    }
}
