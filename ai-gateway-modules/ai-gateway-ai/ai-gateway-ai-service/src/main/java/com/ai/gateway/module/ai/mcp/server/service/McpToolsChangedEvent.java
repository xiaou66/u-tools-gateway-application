package com.ai.gateway.module.ai.mcp.server.service;

/**
 * MCP 工具快照变化事件，供运行态向有权限的活跃 Session 定向发送列表变化通知。
 *
 * @param serverId 发生变化的外部 MCP Server 主键
 */
public record McpToolsChangedEvent(Long serverId) {
}
