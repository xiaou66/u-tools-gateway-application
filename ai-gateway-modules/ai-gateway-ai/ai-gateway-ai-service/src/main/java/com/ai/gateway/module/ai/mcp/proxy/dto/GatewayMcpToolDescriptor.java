package com.ai.gateway.module.ai.mcp.proxy.dto;

/**
 * Gateway 对外暴露的 MCP 工具描述。
 *
 * <p>名称已经带外部 Server 命名空间，例如 {@code jira.search_issue}。该 DTO
 * 面向 Gateway MCP 的 tools/list 和代理调用校验，不包含外部服务凭证。</p>
 *
 * @param name Gateway 对外暴露工具名
 * @param description 工具说明
 * @param inputSchemaJson MCP 工具输入 schema
 * @param serverId 外部 MCP Server 主键，用于定向列表变化通知
 * @param serverKey 外部 MCP Server 标识
 * @param externalToolName 外部 MCP 原始工具名
 * @param riskLevel Gateway 侧风险等级
 */
public record GatewayMcpToolDescriptor(
        String name,
        String description,
        String inputSchemaJson,
        Long serverId,
        String serverKey,
        String externalToolName,
        String riskLevel) {
}
