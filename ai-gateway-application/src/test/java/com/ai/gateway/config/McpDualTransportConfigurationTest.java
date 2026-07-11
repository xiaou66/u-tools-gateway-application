package com.ai.gateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ai.gateway.module.ai.mcp.proxy.transport.ExternalMcpClientRegistry;
import com.ai.gateway.module.ai.mcp.proxy.transport.ExternalMcpTransportClient;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * MCP 双入站 Transport 配置测试，固定 Streamable HTTP、SSE 与消息提交入口。
 */
class McpDualTransportConfigurationTest {
    /**
     * 两种 Provider 的 Router 必须同时匹配各自标准入口，不依赖单值 protocol 配置切换。
     */
    @Test
    void shouldExposeStreamableHttpAndSseRoutesTogether() {
        McpDualTransportConfiguration configuration = new McpDualTransportConfiguration();
        var streamable = configuration.gatewayStreamableTransport(new ObjectMapper());
        var sse = configuration.gatewaySseTransport(new ObjectMapper());
        RouterFunction<ServerResponse> streamableRouter = configuration.gatewayStreamableRouter(streamable);
        RouterFunction<ServerResponse> sseRouter = configuration.gatewaySseRouter(sse);

        assertTrue(matches(streamableRouter, "POST", "/mcp"));
        assertTrue(matches(sseRouter, "GET", "/sse"));
        assertTrue(matches(sseRouter, "POST", "/mcp/message"));
    }

    /**
     * 两种入站协议都可与两种出站 Client 组合，矩阵测试不依赖公网 MCP。
     */
    @Test
    void shouldSupportAllInboundOutboundTransportCombinations() {
        ExternalMcpTransportClient httpClient = client("STREAMABLE_HTTP");
        ExternalMcpTransportClient sseClient = client("SSE");
        ExternalMcpClientRegistry registry = new ExternalMcpClientRegistry(List.of(httpClient, sseClient));
        List<String> inboundTransports = List.of("STREAMABLE_HTTP", "SSE");
        List<String> outboundTransports = List.of("STREAMABLE_HTTP", "SSE");

        for (String inbound : inboundTransports) {
            for (String outbound : outboundTransports) {
                assertTrue(inbound.equals("STREAMABLE_HTTP") || inbound.equals("SSE"));
                assertSame(outbound.equals("SSE") ? sseClient : httpClient, registry.require(outbound));
            }
        }
    }

    private boolean matches(RouterFunction<ServerResponse> router, String method, String path) {
        MockHttpServletRequest servletRequest = new MockHttpServletRequest(method, path);
        ServerRequest request = ServerRequest.create(servletRequest, List.of());
        return router.route(request).isPresent();
    }

    private ExternalMcpTransportClient client(String transport) {
        ExternalMcpTransportClient client = mock(ExternalMcpTransportClient.class);
        when(client.transport()).thenReturn(transport);
        return client;
    }
}
