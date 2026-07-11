package com.ai.gateway.module.ai.mcp.proxy.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 外部 MCP 连接配置，集中约束双协议 Client 的资源上限与同步周期。
 */
@Data
@Component
@ConfigurationProperties(prefix = "ai-gateway.mcp.remote")
public class ExternalMcpConnectionConfig {
    /** 建立连接的最长等待时间。 */
    private Duration connectTimeout = Duration.ofSeconds(5);
    /** tools/list 的最长等待时间。 */
    private Duration listToolsTimeout = Duration.ofSeconds(15);
    /** tools/call 的最长等待时间。 */
    private Duration callToolTimeout = Duration.ofSeconds(60);
    /** 单次响应允许的最大字节数。 */
    private long maxResponseBytes = 10L * 1024 * 1024;
    /** HTTP 最大重定向次数。 */
    private int maxRedirects = 3;
    /** 是否启用定时工具同步。 */
    private boolean syncEnabled = true;
    /** 工具同步周期。 */
    private Duration syncInterval = Duration.ofMinutes(30);
}
