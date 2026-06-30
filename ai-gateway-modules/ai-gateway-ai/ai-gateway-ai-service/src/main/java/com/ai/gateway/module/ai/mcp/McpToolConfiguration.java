package com.ai.gateway.module.ai.mcp;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MCP 工具注册配置。
 *
 * <p>Spring AI MCP Server 通过 ToolCallbackProvider 发现可暴露工具。
 * 当前只注册只读上下文工具，不注册任何外部执行类工具。</p>
 */
@Configuration
public class McpToolConfiguration {

    /**
     * 注册只读 MCP 上下文工具。
     *
     * @param tools MCP 只读工具对象
     * @return Spring AI 工具回调提供器
     */
    @Bean
    public ToolCallbackProvider mcpContextToolCallbackProvider(McpContextTools tools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(tools)
                .build();
    }
}
