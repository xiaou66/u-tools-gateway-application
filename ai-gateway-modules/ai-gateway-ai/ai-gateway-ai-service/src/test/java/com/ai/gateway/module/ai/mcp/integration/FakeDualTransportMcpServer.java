package com.ai.gateway.module.ai.mcp.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 本地双协议 MCP 测试服务，用于在无公网依赖的情况下验证真实 SDK 协议交换。
 */
final class FakeDualTransportMcpServer implements AutoCloseable {
    /** JSON 序列化器。 */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    /** 测试请求最长等待时间。 */
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(3);
    /** 人工慢调用的等待时间。 */
    private static final long SLOW_CALL_MILLIS = 50L;

    /** 底层本地 HTTP 服务。 */
    private final HttpServer server;
    /** SSE 写入锁，保证并发响应不会交叉破坏事件边界。 */
    private final Object sseWriteLock = new Object();
    /** 当前 SSE 事件流。 */
    private volatile OutputStream sseOutput;
    /** 是否启用用于验证 list_changed 的新增工具。 */
    private volatile boolean changedToolEnabled;
    /** 是否让下一次 Streamable HTTP tools/list 主动断流。 */
    private final AtomicBoolean failNextStreamableList = new AtomicBoolean();
    /** Streamable HTTP initialize 次数，用于证明外部 Session 已重建。 */
    private final AtomicInteger streamableInitializeCount = new AtomicInteger();

    /**
     * 创建测试服务，调用方应通过 {@link #start()} 启动。
     *
     * @param server 已绑定随机端口的 HTTP 服务
     */
    private FakeDualTransportMcpServer(HttpServer server) {
        this.server = server;
    }

    /**
     * 启动同时支持 Streamable HTTP 与 SSE 的本地服务。
     *
     * @return 已启动的测试服务
     * @throws IOException 端口绑定失败
     */
    static FakeDualTransportMcpServer start() throws IOException {
        HttpServer httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        FakeDualTransportMcpServer fixture = new FakeDualTransportMcpServer(httpServer);
        httpServer.createContext("/mcp", fixture::handleStreamableHttp);
        httpServer.createContext("/sse", fixture::handleSseConnect);
        httpServer.createContext("/messages", fixture::handleSseMessage);
        httpServer.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        httpServer.start();
        return fixture;
    }

    /**
     * 使用指定协议创建并初始化真实 MCP SDK Client。
     *
     * @param transport 传输协议
     * @return 已完成 initialize 的客户端
     */
    McpSyncClient connect(Transport transport) {
        String baseUri = "http://127.0.0.1:" + server.getAddress().getPort();
        var clientTransport = transport == Transport.STREAMABLE_HTTP
                ? HttpClientStreamableHttpTransport.builder(baseUri).endpoint("/mcp").build()
                : HttpClientSseClientTransport.builder(baseUri).sseEndpoint("/sse").build();
        McpSyncClient client = McpClient.sync(clientTransport)
                .initializationTimeout(REQUEST_TIMEOUT)
                .requestTimeout(REQUEST_TIMEOUT)
                .build();
        client.initialize();
        return client;
    }

    /**
     * 返回生产 Client 可直接使用的完整测试 Endpoint。
     *
     * @param transport 传输协议
     * @return HTTP 或 SSE Endpoint
     */
    String endpoint(Transport transport) {
        String path = transport == Transport.STREAMABLE_HTTP ? "/mcp" : "/sse";
        return "http://127.0.0.1:" + server.getAddress().getPort() + path;
    }

    /**
     * 让后续 tools/list 返回新增工具，用于模拟外部 Server 的工具快照变化。
     */
    void enableChangedTool() {
        changedToolEnabled = true;
    }

    /**
     * 让下一次 Streamable HTTP tools/list 在响应前断流，此后自动恢复正常。
     */
    void failNextStreamableListRequest() {
        failNextStreamableList.set(true);
    }

    /**
     * 返回 Streamable HTTP initialize 总次数，供测试判断是否建立了新 Session。
     */
    int streamableInitializeCount() {
        return streamableInitializeCount.get();
    }

    /**
     * 停止测试服务并终止可能仍保持的 SSE 长连接。
     */
    @Override
    public void close() {
        closeSseOutput();
        server.stop(0);
    }

    /**
     * 处理 Streamable HTTP 请求；测试服务采用请求响应模式，不开启独立 GET 通知流。
     */
    private void handleStreamableHttp(HttpExchange exchange) throws IOException {
        if ("GET".equals(exchange.getRequestMethod())) {
            writeJson(exchange, 405, errorResponse(null, -32000, "GET notification stream is disabled"));
            return;
        }
        JsonNode request = OBJECT_MAPPER.readTree(exchange.getRequestBody());
        if (isNotification(request)) {
            writeEmpty(exchange, 202);
            return;
        }
        String method = request.path("method").asText();
        if ("initialize".equals(method)) {
            streamableInitializeCount.incrementAndGet();
        }
        if ("tools/list".equals(method) && failNextStreamableList.compareAndSet(true, false)) {
            exchange.close();
            return;
        }
        if (isUnknownResultCall(request)) {
            exchange.close();
            return;
        }
        writeJson(exchange, 200, responseFor(request));
    }

    /**
     * 建立 SSE 事件流并下发当前会话的消息提交地址。
     */
    private void handleSseConnect(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        exchange.sendResponseHeaders(200, 0);
        synchronized (sseWriteLock) {
            sseOutput = exchange.getResponseBody();
            writeSseEvent("endpoint", "/messages");
        }
    }

    /**
     * 接收 SSE Client 提交的 JSON-RPC 消息，并把请求结果写回已建立的事件流。
     */
    private void handleSseMessage(HttpExchange exchange) throws IOException {
        JsonNode request = OBJECT_MAPPER.readTree(exchange.getRequestBody());
        writeEmpty(exchange, 202);
        if (isNotification(request)) {
            return;
        }
        synchronized (sseWriteLock) {
            writeSseEvent("message", responseFor(request));
        }
    }

    /**
     * 根据 MCP 方法生成协议响应，未知方法显式返回 JSON-RPC 错误。
     */
    private String responseFor(JsonNode request) throws IOException {
        JsonNode id = request.path("id");
        String method = request.path("method").asText();
        return switch (method) {
            case "initialize" -> successResponse(id, initializeResult(request.path("params")));
            case "tools/list" -> successResponse(id, toolsResult());
            case "tools/call" -> callToolResponse(id, request.path("params"));
            default -> errorResponse(id, -32601, "Method not found: " + method);
        };
    }

    /**
     * 生成 initialize 结果，声明工具能力供客户端继续完成生命周期。
     */
    private String initializeResult(JsonNode params) throws IOException {
        String protocolVersion = OBJECT_MAPPER.writeValueAsString(params.path("protocolVersion").asText());
        return "{\"protocolVersion\":" + protocolVersion + ","
                + "\"capabilities\":{\"tools\":{\"listChanged\":true}},"
                + "\"serverInfo\":{\"name\":\"fake-dual-transport\",\"version\":\"1.0.0\"}}";
    }

    /**
     * 返回三个固定工具，后续生命周期测试可分别模拟正常、慢调用与结果未知。
     */
    private String toolsResult() {
        String changedTool = changedToolEnabled
                ? "," + tool("changed_echo", "变化后的回显工具")
                : "";
        return "{\"tools\":["
                + tool("echo", "回显输入" ) + ","
                + tool("slow_call", "模拟慢调用") + ","
                + tool("unknown_result", "模拟结果未知") + ","
                + tool("business_failure", "模拟外部业务失败") + changedTool + "]}";
    }

    /** 执行正常测试工具；unknown_result 由 HTTP 入口提前断流。 */
    private String callToolResponse(JsonNode id, JsonNode params) throws IOException {
        String name = params.path("name").asText();
        String value = params.path("arguments").path("value").asText();
        if ("business_failure".equals(name)) {
            String result = "{\"content\":[{\"type\":\"text\",\"text\":\"业务校验失败\"}],\"isError\":true}";
            return successResponse(id, result);
        }
        if ("slow_call".equals(name)) {
            try {
                Thread.sleep(SLOW_CALL_MILLIS);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return errorResponse(id, -32603, "slow_call interrupted");
            }
        }
        if (!"echo".equals(name)
                && !"slow_call".equals(name)
                && !"unknown_result".equals(name)
                && !(changedToolEnabled && "changed_echo".equals(name))) {
            return errorResponse(id, -32602, "Unknown tool: " + name);
        }
        String result = "{\"content\":[{\"type\":\"text\",\"text\":"
                + OBJECT_MAPPER.writeValueAsString(value) + "}],\"isError\":false}";
        return successResponse(id, result);
    }

    /**
     * 构造单个工具描述，所有测试工具共享最小字符串输入 Schema。
     */
    private String tool(String name, String description) {
        return "{\"name\":\"" + name + "\",\"description\":\"" + description + "\","
                + "\"inputSchema\":{\"type\":\"object\",\"properties\":{"
                + "\"value\":{\"type\":\"string\"}}}}";
    }

    /**
     * 判断消息是否为不要求响应的 JSON-RPC 通知。
     */
    private boolean isNotification(JsonNode request) {
        return !request.has("id");
    }

    /** 识别用于制造调用结果未知的工具请求。 */
    private boolean isUnknownResultCall(JsonNode request) {
        return "tools/call".equals(request.path("method").asText())
                && "unknown_result".equals(request.path("params").path("name").asText());
    }

    /**
     * 包装 JSON-RPC 成功响应。
     */
    private String successResponse(JsonNode id, String result) {
        return "{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"result\":" + result + "}";
    }

    /**
     * 包装 JSON-RPC 错误响应。
     */
    private String errorResponse(JsonNode id, int code, String message) throws IOException {
        String responseId = id == null ? "null" : id.toString();
        return "{\"jsonrpc\":\"2.0\",\"id\":" + responseId + ",\"error\":{\"code\":"
                + code + ",\"message\":" + OBJECT_MAPPER.writeValueAsString(message) + "}}";
    }

    /**
     * 写入 JSON HTTP 响应并关闭当前请求。
     */
    private void writeJson(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    /**
     * 写入无响应体的 HTTP 状态，供通知与 SSE 消息提交使用。
     */
    private void writeEmpty(HttpExchange exchange, int status) throws IOException {
        exchange.sendResponseHeaders(status, -1);
        exchange.close();
    }

    /**
     * 写入完整 SSE 事件并立即刷新，保证等待中的 SDK Client 可及时消费。
     */
    private void writeSseEvent(String event, String data) throws IOException {
        if (sseOutput == null) {
            throw new IOException("SSE event stream is not connected");
        }
        String payload = "event: " + event + "\n" + "data: " + data + "\n\n";
        sseOutput.write(payload.getBytes(StandardCharsets.UTF_8));
        sseOutput.flush();
    }

    /**
     * 关闭 SSE 流；重复关闭不会影响测试清理。
     */
    private void closeSseOutput() {
        synchronized (sseWriteLock) {
            if (sseOutput == null) {
                return;
            }
            try {
                sseOutput.close();
            } catch (IOException ignored) {
                // 测试服务停止时连接可能已由客户端关闭，无需改变测试结论。
            } finally {
                sseOutput = null;
            }
        }
    }

    /**
     * 测试服务支持的两种远程传输协议。
     */
    enum Transport {
        /** Streamable HTTP。 */
        STREAMABLE_HTTP,
        /** 传统 SSE。 */
        SSE
    }
}
