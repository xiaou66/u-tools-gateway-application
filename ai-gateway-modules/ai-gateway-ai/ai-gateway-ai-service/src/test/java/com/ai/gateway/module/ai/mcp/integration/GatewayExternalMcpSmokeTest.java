package com.ai.gateway.module.ai.mcp.integration;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 真实 Gateway 外部 MCP 冒烟测试，显式验证 HTTP/SSE 入站后的动态工具暴露与代理调用。
 */
class GatewayExternalMcpSmokeTest {
    /** 真实 Gateway 请求超时。 */
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);

    /**
     * 两种入站协议都必须通过 Gateway 调用 Context7 与 DeepWiki，而不是绕过聚合层。
     *
     * @param transport Gateway 入站协议
     */
    @ParameterizedTest
    @EnumSource(FakeDualTransportMcpServer.Transport.class)
    void shouldListAndCallExternalToolsThroughGateway(
            FakeDualTransportMcpServer.Transport transport) {
        Assumptions.assumeTrue(Boolean.getBoolean("gatewayMcpSmoke"),
                "真实 Gateway 冒烟默认关闭；使用 -DgatewayMcpSmoke=true 显式开启");
        String token = System.getenv("GATEWAY_MCP_TOKEN");
        Assumptions.assumeTrue(token != null && token.startsWith("uai_mcp_"),
                "必须通过 GATEWAY_MCP_TOKEN 提供临时 MCP Token");
        String baseUri = System.getProperty("gatewayMcpBaseUri", "http://127.0.0.1:18080");

        try (McpSyncClient client = connect(baseUri, token, transport)) {
            List<String> toolNames = client.listTools().tools().stream().map(McpSchema.Tool::name).toList();
            assertTrue(toolNames.contains("context7.resolve-library-id"),
                    () -> "Gateway 未暴露 context7.resolve-library-id，实际工具=" + toolNames);
            assertTrue(toolNames.contains("deepwiki.read_wiki_structure"),
                    () -> "Gateway 未暴露 deepwiki.read_wiki_structure，实际工具=" + toolNames);

            assertSuccessful(client.callTool(new McpSchema.CallToolRequest(
                    "context7.resolve-library-id",
                    Map.of("libraryName", "react", "query", "React hooks reference"))));
            assertSuccessful(client.callTool(new McpSchema.CallToolRequest(
                    "deepwiki.read_wiki_structure", Map.of("repoName", "facebook/react"))));
        }
    }

    /**
     * 根据参数创建带 Bearer Token 的真实 MCP SDK Client，并完成 initialize。
     */
    private McpSyncClient connect(
            String baseUri, String token, FakeDualTransportMcpServer.Transport transport) {
        var clientTransport = transport == FakeDualTransportMcpServer.Transport.STREAMABLE_HTTP
                ? HttpClientStreamableHttpTransport.builder(baseUri)
                        .endpoint("/mcp")
                        .customizeRequest(builder -> builder.header("Authorization", "Bearer " + token))
                        .build()
                : HttpClientSseClientTransport.builder(baseUri)
                        .sseEndpoint("/sse")
                        .customizeRequest(builder -> builder.header("Authorization", "Bearer " + token))
                        .build();
        McpSyncClient client = McpClient.sync(clientTransport)
                .initializationTimeout(REQUEST_TIMEOUT)
                .requestTimeout(REQUEST_TIMEOUT)
                .build();
        client.initialize();
        return client;
    }

    /**
     * 外部工具调用只有显式错误或空内容才视为失败，兼容省略可选 isError 字段的服务。
     */
    private void assertSuccessful(McpSchema.CallToolResult result) {
        assertFalse(Boolean.TRUE.equals(result.isError()), "Gateway 外部工具调用返回 isError=true");
        assertFalse(result.content().isEmpty(), "Gateway 外部工具调用返回空内容");
    }
}
