package com.ai.gateway.module.ai.mcp.proxy.support;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.mcp.proxy.transport.ExternalMcpSessionManager;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 远程外部 MCP 客户端，复用 SDK 会话并将协议模型转换为 Gateway 内部描述。
 */
@Component
@RequiredArgsConstructor
public class RemoteExternalMcpClient implements ExternalMcpClient {
    private final ExternalMcpSessionManager sessionManager;
    private final ObjectMapper objectMapper;

    /**
     * 读取远程工具列表；只读请求在连接失效后允许重建并重试一次。
     *
     * @param server 外部 MCP Server 配置
     * @return 工具描述列表
     */
    @Override
    public List<ExternalMcpToolDescriptor> listTools(AiMcpServerDO server) {
        try {
            return listToolsOnce(server);
        } catch (RuntimeException firstFailure) {
            sessionManager.invalidate(server.getId());
            return listToolsOnce(server);
        }
    }

    /**
     * 调用远程工具；请求发送后失败可能代表结果未知，因此绝不自动重放。
     *
     * @param server 外部 MCP Server 配置
     * @param toolName 外部 MCP 原始工具名
     * @param arguments 工具参数
     * @return SDK 工具调用结果
     */
    @Override
    public Object callTool(AiMcpServerDO server, String toolName, Map<String, Object> arguments) {
        McpSyncClient client = sessionManager.getOrCreate(server);
        try {
            return client.callTool(new McpSchema.CallToolRequest(toolName, arguments));
        } catch (RuntimeException ex) {
            throw new ExternalMcpCallResultUnknownException(ex);
        }
    }

    private List<ExternalMcpToolDescriptor> listToolsOnce(AiMcpServerDO server) {
        McpSchema.ListToolsResult result = sessionManager.getOrCreate(server).listTools();
        if (result == null || result.tools() == null) {
            return List.of();
        }
        return result.tools().stream().map(this::toDescriptor).toList();
    }

    private ExternalMcpToolDescriptor toDescriptor(McpSchema.Tool tool) {
        return new ExternalMcpToolDescriptor(
                tool.name(), tool.title(), serializeSchema(tool.inputSchema()), tool.description());
    }

    private String serializeSchema(McpSchema.JsonSchema schema) {
        try {
            return objectMapper.writeValueAsString(schema);
        } catch (JsonProcessingException ex) {
            throw exception(GlobalErrorCodeConstants.INTERNAL_SERVER_ERROR, "外部 MCP Tool Schema 序列化失败");
        }
    }
}
