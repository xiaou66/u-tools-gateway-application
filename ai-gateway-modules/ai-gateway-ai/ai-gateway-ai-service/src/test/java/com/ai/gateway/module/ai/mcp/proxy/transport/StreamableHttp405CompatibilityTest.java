package com.ai.gateway.module.ai.mcp.proxy.transport;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.slf4j.LoggerFactory.getLogger;

/**
 * Streamable HTTP 兼容性测试，复现仅拒绝独立 GET 通知流的远程 MCP Server。
 */
class StreamableHttp405CompatibilityTest {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String JSON_CONTENT_TYPE = "application/json; charset=utf-8";
    private static final String PROTOCOL_VERSION = "2025-06-18";
    private static final int METHOD_NOT_ALLOWED = 405;

    private HttpServer server;
    private String endpoint;

    /**
     * 每个用例启动独立的本地服务，避免网络状态与请求记录互相污染。
     */
    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/mcp", this::handleRequest);
        server.start();
        endpoint = "http://127.0.0.1:" + server.getAddress().getPort() + "/mcp";
    }

    /**
     * 测试结束必须释放监听端口，避免后续模块测试受残留线程影响。
     */
    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    /**
     * 服务端拒绝可选通知流时，客户端应保持请求响应模式且不报告 Transport 异常。
     */
    @Test
    void shouldUseRequestResponseModeWhenNotificationStreamReturns405() throws InterruptedException {
        McpTransportWarningFilter compatibilityFilter = new McpTransportWarningFilter();
        compatibilityFilter.register();
        Logger lifecycleLogger = (Logger) getLogger("io.modelcontextprotocol.client.LifecycleInitializer");
        ListAppender<ILoggingEvent> events = new ListAppender<>();
        events.start();
        lifecycleLogger.addAppender(events);
        HttpClientStreamableHttpTransport transport = HttpClientStreamableHttpTransport.builder(endpoint)
                .build();

        try (McpSyncClient client = McpClient.sync(transport)
                .initializationTimeout(Duration.ofSeconds(3))
                .requestTimeout(Duration.ofSeconds(3))
                .build()) {
            client.initialize();
            assertEquals(1, client.listTools().tools().size());
            TimeUnit.MILLISECONDS.sleep(500);
            assertTrue(events.list.stream().noneMatch(this::isTransportWarning));
        } finally {
            lifecycleLogger.detachAppender(events);
            events.stop();
            compatibilityFilter.unregister();
        }
    }

    private boolean isTransportWarning(ILoggingEvent event) {
        return event.getLevel().isGreaterOrEqual(Level.WARN)
                && "Handling exception".equals(event.getFormattedMessage())
                && event.getThrowableProxy() != null
                && event.getThrowableProxy().getMessage().contains("Invalid SSE response. Status code: 405");
    }

    private void handleRequest(HttpExchange exchange) throws IOException {
        if ("GET".equals(exchange.getRequestMethod())) {
            writeResponse(exchange, METHOD_NOT_ALLOWED,
                    "{\"jsonrpc\":\"2.0\",\"error\":{\"code\":-32000,"
                            + "\"message\":\"Server does not support GET requests\"},\"id\":null}");
            return;
        }
        JsonNode request = OBJECT_MAPPER.readTree(exchange.getRequestBody());
        String method = request.path("method").asText();
        if ("notifications/initialized".equals(method)) {
            exchange.sendResponseHeaders(202, -1);
            exchange.close();
            return;
        }
        String result = "tools/list".equals(method)
                ? "{\"tools\":[{\"name\":\"search\",\"description\":\"搜索\","
                        + "\"inputSchema\":{\"type\":\"object\",\"properties\":{}}}]}"
                : "{\"protocolVersion\":\"" + PROTOCOL_VERSION + "\","
                        + "\"capabilities\":{\"tools\":{}},"
                        + "\"serverInfo\":{\"name\":\"compatibility-fixture\",\"version\":\"1.0.0\"}}";
        writeResponse(exchange, 200,
                "{\"jsonrpc\":\"2.0\",\"id\":" + request.path("id") + ",\"result\":" + result + "}");
    }

    private void writeResponse(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", JSON_CONTENT_TYPE);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
