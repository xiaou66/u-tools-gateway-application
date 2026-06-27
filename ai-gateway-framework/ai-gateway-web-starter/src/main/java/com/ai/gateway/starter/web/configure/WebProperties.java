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
     * CORS 跨域规则，用于前后端分离开发、控制台联调和 MCP 客户端浏览器调用。
     *
     * <p>第一批后台接口仍处于内网开发阶段，默认值刻意保持宽松，避免浏览器因
     * {@code Authorization} 等请求头触发预检后被 Spring MVC 拦截。生产环境如果需要
     * 收紧边界，可以通过配置覆盖允许的来源、方法和请求头。</p>
     */
    @NotNull(message = "CORS 配置不能为空")
    private Cors cors = new Cors();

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

    /**
     * CORS 配置项，集中控制浏览器跨域预检和真实请求的放行范围。
     */
    @Data
    public static class Cors {
        /**
         * 是否启用 CORS 放行；关闭后完全交给外部网关或反向代理处理跨域。
         */
        private boolean enabled = true;

        /**
         * 跨域路径范围，默认覆盖所有接口，保证 admin 与 app 前缀都能通过预检。
         */
        @NotEmpty(message = "CORS 路径不能为空")
        private String pathPattern = "/**";

        /**
         * 允许的来源模式；使用模式而不是固定来源，方便本地端口和内网域名联调。
         */
        @NotEmpty(message = "CORS 来源不能为空")
        private String allowedOriginPatterns = "*";

        /**
         * 允许的请求方法，必须包含 OPTIONS 才能通过浏览器预检。
         */
        @NotEmpty(message = "CORS 方法不能为空")
        private String allowedMethods = "GET,POST,PUT,DELETE,OPTIONS";

        /**
         * 允许的请求头，默认全部放行以支持 Authorization 和后续自定义客户端头。
         */
        @NotEmpty(message = "CORS 请求头不能为空")
        private String allowedHeaders = "*";

        /**
         * 允许浏览器读取的响应头，默认全部暴露，便于后续下载、链路追踪等场景扩展。
         */
        @NotEmpty(message = "CORS 响应头不能为空")
        private String exposedHeaders = "*";

        /**
         * 是否允许携带凭证；使用 origin pattern 时可以与宽松来源共存。
         */
        private boolean allowCredentials = true;

        /**
         * 预检缓存秒数，减少浏览器频繁发送 OPTIONS 请求。
         */
        private long maxAge = 3600L;
    }
}
