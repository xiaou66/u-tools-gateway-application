package com.ai.gateway.module.ai.mcp.token.support;

import com.ai.gateway.module.ai.mcp.token.service.AiMcpAccessTokenService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * MCP 鉴权装配配置，仅拦截协议入口，不改变管理后台的 Sa-Token 行为。
 */
@Configuration
public class McpAuthenticationConfiguration {
    /**
     * 注册 Bearer Token 解析器。
     */
    @Bean
    public McpBearerTokenResolver mcpBearerTokenResolver() {
        return new McpBearerTokenResolver();
    }

    /**
     * 注册进程内 MCP Session 身份表。
     */
    @Bean
    public McpSessionAccessRegistry mcpSessionAccessRegistry() {
        return new McpSessionAccessRegistry();
    }

    /**
     * 注册 MCP 入站拦截器。
     */
    @Bean
    public McpAuthenticationInterceptor mcpAuthenticationInterceptor(
            McpBearerTokenResolver resolver,
            AiMcpAccessTokenService tokenService,
            McpSessionAccessRegistry sessionRegistry) {
        return new McpAuthenticationInterceptor(resolver, tokenService, sessionRegistry);
    }

    /**
     * 将鉴权限制在 MCP 双协议 Endpoint。
     */
    @Bean
    public WebMvcConfigurer mcpAuthenticationWebMvcConfigurer(McpAuthenticationInterceptor interceptor) {
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(InterceptorRegistry registry) {
                registry.addInterceptor(interceptor)
                        .addPathPatterns("/mcp", "/mcp/**", "/sse", "/sse/**")
                        .order(Ordered.HIGHEST_PRECEDENCE + 1);
            }
        };
    }
}
