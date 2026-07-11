package com.ai.gateway.module.ai.mcp.proxy.support;

/**
 * 外部 MCP 工具描述，表示 tools/list 返回后进入 Gateway 快照前的原始元数据。
 */
public record ExternalMcpToolDescriptor(
        String name,
        String displayName,
        String inputSchemaJson,
        String description) {
}
