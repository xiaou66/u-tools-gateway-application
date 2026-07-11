package com.ai.gateway.module.ai.mcp.runtime;

import com.ai.gateway.module.ai.mcp.proxy.service.McpGatewayToolProxyService;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Gateway 动态工具调用路由，把 MCP SDK 请求交给现有授权与审计代理链路。
 */
@Component
@RequiredArgsConstructor
public class GatewayToolCallRouter {
    private final McpGatewayToolProxyService proxyService;

    /**
     * 调用前由代理服务重新解析可见工具，避免使用过期 tools/list 结果越权。
     *
     * @param context MCP Token 访问上下文
     * @param exposedName Gateway 工具名
     * @param arguments 工具参数
     * @return MCP SDK 调用结果
     */
    public McpSchema.CallToolResult call(
            McpAccessContext context, String exposedName, Map<String, Object> arguments) {
        Object result = proxyService.callTool(context, exposedName, arguments);
        if (result instanceof McpSchema.CallToolResult callToolResult) {
            return callToolResult;
        }
        return McpSchema.CallToolResult.builder()
                .addTextContent(String.valueOf(result))
                .isError(false)
                .build();
    }
}
