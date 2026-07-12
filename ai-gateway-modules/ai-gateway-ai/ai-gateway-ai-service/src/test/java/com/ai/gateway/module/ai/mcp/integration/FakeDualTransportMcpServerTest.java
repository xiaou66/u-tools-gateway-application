package com.ai.gateway.module.ai.mcp.integration;

import com.ai.gateway.module.ai.mcp.proxy.transport.McpTransportWarningFilter;
import com.ai.gateway.module.ai.mcp.proxy.config.ExternalMcpConnectionConfig;
import com.ai.gateway.module.ai.mcp.proxy.config.ExternalMcpCredentialParser;
import com.ai.gateway.module.ai.mcp.proxy.transport.ExternalMcpTransportClient;
import com.ai.gateway.module.ai.mcp.proxy.transport.SseMcpTransportClient;
import com.ai.gateway.module.ai.mcp.proxy.transport.StreamableHttpMcpTransportClient;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * 本地双协议 MCP 夹具契约测试，确保默认自动化不依赖公网服务。
 */
class FakeDualTransportMcpServerTest {
    /**
     * HTTP 与 SSE 必须通过真实 SDK Client 完成握手、列举工具和调用工具。
     *
     * @param transport 待验证的远程传输协议
     */
    @ParameterizedTest
    @EnumSource(FakeDualTransportMcpServer.Transport.class)
    void shouldInitializeListAndCallThroughBothTransports(
            FakeDualTransportMcpServer.Transport transport) throws Exception {
        McpTransportWarningFilter warningFilter = new McpTransportWarningFilter();
        warningFilter.register();
        try (FakeDualTransportMcpServer server = FakeDualTransportMcpServer.start();
                McpSyncClient client = server.connect(transport)) {
            assertEquals("fake-dual-transport", client.getServerInfo().name());
            assertBaseTools(client);

            McpSchema.CallToolResult result = client.callTool(new McpSchema.CallToolRequest(
                    "echo", Map.of("value", transport.name())));

            assertFalse(result.isError());
            assertEquals(transport.name(), ((McpSchema.TextContent) result.content().getFirst()).text());
        } finally {
            warningFilter.unregister();
        }
    }

    /**
     * 生产出站 Client 必须能连接本地双协议服务，避免矩阵测试只验证测试夹具自身。
     *
     * @param transport 待验证的生产传输实现
     */
    @ParameterizedTest
    @EnumSource(FakeDualTransportMcpServer.Transport.class)
    void shouldConnectThroughProductionOutboundClients(
            FakeDualTransportMcpServer.Transport transport) throws Exception {
        McpTransportWarningFilter warningFilter = new McpTransportWarningFilter();
        warningFilter.register();
        try (FakeDualTransportMcpServer fixture = FakeDualTransportMcpServer.start()) {
            ExternalMcpTransportClient outboundClient = productionClient(transport);
            AiMcpServerDO server = new AiMcpServerDO();
            server.setEndpoint(fixture.endpoint(transport));

            try (McpSyncClient client = outboundClient.connect(server)) {
                assertBaseTools(client);
                McpSchema.CallToolResult result = client.callTool(new McpSchema.CallToolRequest(
                        "echo", Map.of("value", "production-" + transport.name())));
                assertEquals("production-" + transport.name(),
                        ((McpSchema.TextContent) result.content().getFirst()).text());
            }
        } finally {
            warningFilter.unregister();
        }
    }

    /**
     * 校验本地夹具的基础工具契约，避免新增验收工具后仅更新数量而遗漏能力语义。
     *
     * @param client 已完成初始化的 MCP Client
     */
    private void assertBaseTools(McpSyncClient client) {
        Set<String> toolNames = client.listTools().tools().stream()
                .map(McpSchema.Tool::name)
                .collect(Collectors.toSet());
        assertEquals(Set.of("echo", "slow_call", "unknown_result", "business_failure"), toolNames);
    }

    /**
     * 按测试参数创建生产 Transport Client，共用与应用相同的凭证与超时配置对象。
     */
    private ExternalMcpTransportClient productionClient(FakeDualTransportMcpServer.Transport transport) {
        ExternalMcpCredentialParser credentialParser = new ExternalMcpCredentialParser(new ObjectMapper());
        ExternalMcpConnectionConfig connectionConfig = new ExternalMcpConnectionConfig();
        return transport == FakeDualTransportMcpServer.Transport.STREAMABLE_HTTP
                ? new StreamableHttpMcpTransportClient(credentialParser, connectionConfig)
                : new SseMcpTransportClient(credentialParser, connectionConfig);
    }
}
