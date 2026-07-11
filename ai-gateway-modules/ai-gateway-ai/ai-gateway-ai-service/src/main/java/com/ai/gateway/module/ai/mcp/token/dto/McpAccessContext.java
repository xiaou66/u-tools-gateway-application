package com.ai.gateway.module.ai.mcp.token.dto;

/**
 * MCP 访问上下文。
 *
 * <p>该上下文由 Gateway MCP 鉴权入口在请求进入时写入，用于把用户级 MCP Token
 * 绑定的用户、项目和可选场景传递给内置上下文工具与外部 MCP 代理。它只保存鉴权后的
 * 最小授权边界，不保存明文 token，避免后续调用链误用凭证。</p>
 *
 * @param tokenId MCP Access Token 记录 ID，用于审计关联
 * @param userId token 所属用户 ID，管理员也按普通用户身份进入该模型
 * @param projectKey token 绑定项目标识，所有 MCP 工具调用都必须收窄到该项目
 * @param scenarioKey token 可选绑定场景；为空时使用项目默认场景
 */
public record McpAccessContext(Long tokenId, Long userId, String projectKey, String scenarioKey) {
}
