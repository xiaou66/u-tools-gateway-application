package com.ai.gateway.module.ai.mcp.runtime;

import com.ai.gateway.module.ai.mcp.proxy.dto.GatewayMcpToolDescriptor;
import com.ai.gateway.module.ai.mcp.proxy.service.McpGatewayToolProxyService;
import com.ai.gateway.module.ai.mcp.proxy.service.McpGatewayToolRegistry;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Gateway 动态 Tool Runtime 测试，固定 SDK 模型转换、调用路由和定向通知语义。
 */
class GatewayDynamicToolProviderTest {
    /**
     * 所有可见风险等级都必须进入 tools/list，风险只作为展示和审计元数据。
     */
    @Test
    void shouldExposeEveryVisibleToolRegardlessOfRisk() {
        McpGatewayToolRegistry registry = mock(McpGatewayToolRegistry.class);
        McpAccessContext context = context(1L);
        when(registry.listVisibleTools(context)).thenReturn(List.of(
                descriptor(10L, "jira.search", "low"),
                descriptor(11L, "prod.delete", "critical")));
        GatewayDynamicToolProvider provider = new GatewayDynamicToolProvider(registry, new ObjectMapper());

        List<McpSchema.Tool> tools = provider.listTools(context);

        assertEquals(List.of("jira.search", "prod.delete"), tools.stream().map(McpSchema.Tool::name).toList());
        assertTrue(provider.canSeeServer(context, 11L));
        assertFalse(provider.canSeeServer(context, 99L));
    }

    /**
     * Router 必须把当前鉴权上下文和原始参数交给现有代理服务再次校验。
     */
    @Test
    void shouldRouteCallThroughAuthorizedProxyService() {
        McpGatewayToolProxyService proxyService = mock(McpGatewayToolProxyService.class);
        GatewayToolCallRouter router = new GatewayToolCallRouter(proxyService);
        McpAccessContext context = context(2L);
        Map<String, Object> arguments = Map.of("query", "bug");
        McpSchema.CallToolResult expected = McpSchema.CallToolResult.builder()
                .addTextContent("ok")
                .isError(false)
                .build();
        when(proxyService.callTool(context, "jira.search", arguments)).thenReturn(expected);

        assertEquals(expected, router.call(context, "jira.search", arguments));
        verify(proxyService).callTool(context, "jira.search", arguments);
    }

    /**
     * 工具变化只通知仍有权看到对应 Server 的活跃 Session。
     */
    @Test
    void shouldNotifyOnlyAuthorizedActiveSessions() {
        GatewayMcpSessionRegistry sessions = new GatewayMcpSessionRegistry();
        AtomicInteger allowedNotifications = new AtomicInteger();
        AtomicInteger deniedNotifications = new AtomicInteger();
        sessions.register("allowed", context(1L), allowedNotifications::incrementAndGet);
        sessions.register("denied", context(2L), deniedNotifications::incrementAndGet);

        sessions.notifyToolsChanged(10L, context -> context.tokenId().equals(1L));

        assertEquals(1, allowedNotifications.get());
        assertEquals(0, deniedNotifications.get());
    }

    private McpAccessContext context(Long tokenId) {
        return new McpAccessContext(tokenId, 9L, "gateway", "default");
    }

    private GatewayMcpToolDescriptor descriptor(Long serverId, String name, String risk) {
        return new GatewayMcpToolDescriptor(
                name, "工具说明", "{\"type\":\"object\",\"properties\":{}}",
                serverId, name.substring(0, name.indexOf('.')), name.substring(name.indexOf('.') + 1), risk);
    }
}
