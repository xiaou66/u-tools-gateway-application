package com.ai.gateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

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

    private boolean matches(RouterFunction<ServerResponse> router, String method, String path) {
        MockHttpServletRequest servletRequest = new MockHttpServletRequest(method, path);
        ServerRequest request = ServerRequest.create(servletRequest, List.of());
        return router.route(request).isPresent();
    }
}
