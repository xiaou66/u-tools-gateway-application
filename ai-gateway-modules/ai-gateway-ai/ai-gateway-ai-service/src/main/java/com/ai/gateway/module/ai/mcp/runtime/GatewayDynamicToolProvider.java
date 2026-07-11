package com.ai.gateway.module.ai.mcp.runtime;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.mcp.proxy.dto.GatewayMcpToolDescriptor;
import com.ai.gateway.module.ai.mcp.proxy.service.McpGatewayToolRegistry;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * Gateway 动态 Tool Provider，把当前 Token 可见快照转换为 MCP SDK tools/list 模型。
 */
@Component
@RequiredArgsConstructor
public class GatewayDynamicToolProvider {
    private final McpGatewayToolRegistry registry;
    private final ObjectMapper objectMapper;

    /**
     * 动态生成当前鉴权上下文可见的外部工具，风险等级不参与过滤。
     *
     * @param context MCP Token 访问上下文
     * @return MCP SDK Tool 列表
     */
    public List<McpSchema.Tool> listTools(McpAccessContext context) {
        return registry.listVisibleTools(context).stream().map(this::toTool).toList();
    }

    /**
     * 判断当前上下文是否能看到指定 Server，用于工具变化定向通知。
     *
     * @param context MCP Token 访问上下文
     * @param serverId Server 主键
     * @return 至少存在一个可见 Tool 时返回 true
     */
    public boolean canSeeServer(McpAccessContext context, Long serverId) {
        return registry.listVisibleTools(context).stream()
                .anyMatch(tool -> serverId.equals(tool.serverId()));
    }

    private McpSchema.Tool toTool(GatewayMcpToolDescriptor descriptor) {
        return new McpSchema.Tool(
                descriptor.name(), null, descriptor.description(), parseSchema(descriptor.inputSchemaJson()),
                null, null, java.util.Map.of("riskLevel", descriptor.riskLevel()));
    }

    private McpSchema.JsonSchema parseSchema(String schemaJson) {
        try {
            return objectMapper.readValue(schemaJson, McpSchema.JsonSchema.class);
        } catch (JsonProcessingException ex) {
            throw exception(GlobalErrorCodeConstants.INTERNAL_SERVER_ERROR, "MCP Tool 输入 Schema 无法解析");
        }
    }
}
