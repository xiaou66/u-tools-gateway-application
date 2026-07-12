package com.ai.gateway.module.ai.mcp.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Gateway 四向协议集成测试，在真实应用上组合两种入站与两种本地出站协议。
 */
class McpGatewayFourWayIntegrationTest {
    /** JSON 序列化器。 */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    /** 管理 API Client。 */
    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();
    /** 测试环境默认 Gateway 地址。 */
    private static final String DEFAULT_BASE_URI = "http://127.0.0.1:18080";
    /** MCP 请求超时。 */
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);

    /**
     * HTTP/SSE 入站分别调用 HTTP/SSE 出站工具，四个调用都必须返回原始组合标识。
     */
    @Test
    void shouldCallToolsAcrossAllInboundOutboundCombinations() throws Exception {
        Assumptions.assumeTrue(Boolean.getBoolean("gatewayMcpSmoke"),
                "四向真实 Gateway 测试默认关闭；使用 -DgatewayMcpSmoke=true 显式开启");
        String baseUri = System.getProperty("gatewayMcpBaseUri", DEFAULT_BASE_URI);
        GatewayFixture fixture = new GatewayFixture(baseUri);

        try (FakeDualTransportMcpServer external = FakeDualTransportMcpServer.start()) {
            fixture.create(external);
            for (FakeDualTransportMcpServer.Transport inbound
                    : FakeDualTransportMcpServer.Transport.values()) {
                try (McpSyncClient client = connect(baseUri, fixture.plainToken(), inbound)) {
                    assertExposed(client, fixture.httpToolName(), fixture.sseToolName());
                    assertEcho(client, fixture.httpToolName(), inbound + "->HTTP");
                    assertEcho(client, fixture.sseToolName(), inbound + "->SSE");
                }
            }
            assertToolsChangedNotification(baseUri, external, fixture);
            assertExternalSessionRebuild(external, fixture);
            try (McpSyncClient client = connect(baseUri, fixture.plainToken(),
                    FakeDualTransportMcpServer.Transport.STREAMABLE_HTTP)) {
                client.listTools();
                fixture.disableToken();
                assertThrows(RuntimeException.class, client::listTools,
                        "Token 禁用后已有 Session 的下一次请求必须失败");
            }
        } finally {
            fixture.close();
        }
    }

    /**
     * 只读 tools/list 断流后，Gateway 必须重建外部 HTTP Session 并重试一次。
     */
    private void assertExternalSessionRebuild(
            FakeDualTransportMcpServer external, GatewayFixture fixture) throws Exception {
        int initializeCount = external.streamableInitializeCount();
        external.failNextStreamableListRequest();
        fixture.syncHttpServerTools();
        assertTrue(external.streamableInitializeCount() > initializeCount,
                "外部 tools/list 断流后未重新 initialize Session");
    }

    /**
     * 远端工具快照重新同步后，Gateway 必须通知活跃客户端并提供刷新后的工具列表。
     */
    private void assertToolsChangedNotification(
            String baseUri, FakeDualTransportMcpServer external, GatewayFixture fixture) throws Exception {
        CountDownLatch changed = new CountDownLatch(1);
        AtomicReference<List<McpSchema.Tool>> refreshedTools = new AtomicReference<>(List.of());
        Consumer<List<McpSchema.Tool>> consumer = tools -> {
            refreshedTools.set(tools);
            changed.countDown();
        };
        try (McpSyncClient client = connect(baseUri, fixture.plainToken(),
                FakeDualTransportMcpServer.Transport.STREAMABLE_HTTP, consumer)) {
            client.listTools();
            external.enableChangedTool();
            fixture.syncHttpServerTools();
            assertTrue(changed.await(5, TimeUnit.SECONDS), "客户端未收到 tools/list_changed");
            assertTrue(refreshedTools.get().stream()
                    .anyMatch(tool -> fixture.changedHttpToolName().equals(tool.name())),
                    () -> "刷新列表缺少动态工具，实际="
                            + refreshedTools.get().stream().map(McpSchema.Tool::name).toList());
        }
    }

    /**
     * 创建带 Bearer Token 的真实 Gateway 入站 Client。
     */
    private McpSyncClient connect(
            String baseUri, String token, FakeDualTransportMcpServer.Transport transport) {
        return connect(baseUri, token, transport, tools -> {
        });
    }

    /**
     * 创建带工具变化消费者的 Gateway 入站 Client，用于验证 list_changed 通知传播。
     */
    private McpSyncClient connect(
            String baseUri,
            String token,
            FakeDualTransportMcpServer.Transport transport,
            Consumer<List<McpSchema.Tool>> toolsChangeConsumer) {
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
                .toolsChangeConsumer(toolsChangeConsumer)
                .build();
        client.initialize();
        return client;
    }

    /**
     * 验证两个出站 Server 的工具都以稳定命名空间暴露。
     */
    private void assertExposed(McpSyncClient client, String httpToolName, String sseToolName) {
        List<String> names = client.listTools().tools().stream().map(McpSchema.Tool::name).toList();
        assertTrue(names.contains(httpToolName), () -> "缺少 HTTP 出站工具，实际=" + names);
        assertTrue(names.contains(sseToolName), () -> "缺少 SSE 出站工具，实际=" + names);
    }

    /**
     * 调用指定外部 echo 工具并验证 Gateway 未改变结果。
     */
    private void assertEcho(McpSyncClient client, String toolName, String value) {
        McpSchema.CallToolResult result = client.callTool(
                new McpSchema.CallToolRequest(toolName, Map.of("value", value)));
        assertFalse(Boolean.TRUE.equals(result.isError()), () -> toolName + " 返回 isError=true");
        assertEquals(value, ((McpSchema.TextContent) result.content().getFirst()).text());
    }

    /**
     * 管理真实 Gateway 的临时 Server、权限关系和 Token，确保异常路径也执行清理。
     */
    private static final class GatewayFixture implements AutoCloseable {
        /** Gateway 根地址。 */
        private final String baseUri;
        /** 本轮唯一键前缀。 */
        private final String keyPrefix = "e2e_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        /** HTTP 出站 Server ID。 */
        private Long httpServerId;
        /** SSE 出站 Server ID。 */
        private Long sseServerId;
        /** 临时 MCP Token ID。 */
        private Long tokenId;
        /** 临时 Project ID。 */
        private Long projectId;
        /** 临时 Scenario ID。 */
        private Long scenarioId;
        /** 临时 Capability ID。 */
        private Long capabilityId;
        /** 临时 MCP Token 明文，仅保存在当前测试进程内存。 */
        private String plainToken;
        /** 是否由本测试新建 Scenario-Capability 关系。 */
        private boolean scenarioCapabilityBound;

        /**
         * 创建绑定指定 Gateway 的临时资源管理器。
         *
         * @param baseUri Gateway 根地址
         */
        private GatewayFixture(String baseUri) {
            this.baseUri = baseUri;
        }

        /**
         * 注册双协议外部 Server、同步工具、绑定权限并创建临时 Token。
         */
        private void create(FakeDualTransportMcpServer external) throws Exception {
            scenarioId = post("/admin/ai/scenarios/create", Map.of(
                    "key", keyPrefix + "_scenario", "name", "四向协议场景",
                    "priority", 100, "tagNames", List.of(), "techStackNames", List.of())).longValue();
            projectId = post("/admin/ai/projects/create", Map.of(
                    "key", keyPrefix + "_project", "name", "四向协议项目",
                    "defaultScenarioKey", keyPrefix + "_scenario",
                    "tagNames", List.of(), "techStackNames", List.of())).longValue();
            post("/admin/ai/projects/scenarios/bind",
                    Map.of("projectId", projectId, "scenarioId", scenarioId));
            capabilityId = post("/admin/ai/capabilities/create", Map.of(
                    "key", keyPrefix + "_capability", "name", "四向协议能力", "riskLevel", "low",
                    "tagNames", List.of(), "techStackNames", List.of())).longValue();
            httpServerId = createServer("http", "STREAMABLE_HTTP",
                    external.endpoint(FakeDualTransportMcpServer.Transport.STREAMABLE_HTTP));
            sseServerId = createServer("sse", "SSE",
                    external.endpoint(FakeDualTransportMcpServer.Transport.SSE));
            bindResource(httpServerId);
            bindResource(sseServerId);
            post("/admin/ai/scenarios/capabilities/bind",
                    Map.of("scenarioId", scenarioId, "capabilityId", capabilityId, "priority", 100));
            scenarioCapabilityBound = true;
            JsonNode token = post("/app/ai/mcp-tokens/create",
                    Map.of("name", "四向协议自动化", "projectId", projectId, "scenarioId", scenarioId));
            tokenId = token.path("id").longValue();
            plainToken = token.path("plainToken").textValue();
            assertTrue(plainToken != null && plainToken.startsWith("uai_mcp_"));
        }

        /**
         * 返回只在当前测试进程使用的临时 Token。
         */
        private String plainToken() {
            return plainToken;
        }

        /**
         * 返回 HTTP 出站工具的 Gateway 暴露名。
         */
        private String httpToolName() {
            return keyPrefix + "_http.echo";
        }

        /**
         * 返回 SSE 出站工具的 Gateway 暴露名。
         */
        private String sseToolName() {
            return keyPrefix + "_sse.echo";
        }

        /**
         * 返回 HTTP 出站 Server 新增工具的 Gateway 暴露名。
         */
        private String changedHttpToolName() {
            return keyPrefix + "_http.changed_echo";
        }

        /**
         * 触发 HTTP 出站 Server 重新同步工具快照并发布 Gateway 变化事件。
         */
        private void syncHttpServerTools() throws Exception {
            post("/admin/ai/mcp-servers/sync-tools?serverId=" + httpServerId, Map.of());
        }

        /**
         * 创建外部 MCP Server；服务端会立即同步本地夹具的工具快照。
         */
        private Long createServer(String suffix, String transport, String endpoint) throws Exception {
            JsonNode id = post("/admin/ai/mcp-servers/create", Map.of(
                    "key", keyPrefix + "_" + suffix,
                    "name", "四向协议 " + suffix,
                    "transport", transport,
                    "endpoint", endpoint,
                    "riskLevel", "low"));
            return id.longValue();
        }

        /**
         * 将整个临时 Server 绑定到测试 Capability，使其当前工具快照可见。
         */
        private void bindResource(Long serverId) throws Exception {
            post("/admin/ai/capabilities/resources/bind", Map.of(
                    "capabilityId", capabilityId,
                    "resourceType", "MCP_SERVER",
                    "resourceId", serverId));
        }

        /**
         * 禁用当前测试 Token，用于验证已建立 Session 不会绕过下一次请求鉴权。
         */
        private void disableToken() throws Exception {
            put("/app/ai/mcp-tokens/disable?id=" + tokenId);
        }

        /**
         * 清理顺序先撤销权限，再删除 Server 与 Token；每一步独立执行避免级联失败残留。
         */
        @Override
        public void close() {
            if (scenarioCapabilityBound) {
                delete("/admin/ai/scenarios/capabilities/unbind?scenarioId="
                        + scenarioId + "&capabilityId=" + capabilityId, null);
            }
            unbindResource(httpServerId);
            unbindResource(sseServerId);
            deleteServer(httpServerId);
            deleteServer(sseServerId);
            if (tokenId != null) {
                delete("/app/ai/mcp-tokens/delete?id=" + tokenId, null);
            }
            delete("/admin/ai/projects/scenarios/unbind?projectId="
                    + projectId + "&scenarioId=" + scenarioId, null);
            cleanupCoreConfig();
        }

        /**
         * 撤销单个临时 Server 的 Capability 绑定。
         */
        private void unbindResource(Long serverId) {
            if (serverId == null) {
                return;
            }
            delete("/admin/ai/capabilities/resources/unbind", Map.of(
                    "capabilityId", capabilityId,
                    "resourceType", "MCP_SERVER",
                    "resourceId", serverId));
        }

        /**
         * 物理删除临时 Server 及工具快照。
         */
        private void deleteServer(Long serverId) {
            if (serverId != null) {
                delete("/admin/ai/mcp-servers/delete?id=" + serverId, null);
            }
        }

        /**
         * 调用后台 GET 接口并返回 data 节点。
         */
        private JsonNode get(String path) throws Exception {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUri + path))
                    .header("token", adminToken())
                    .GET()
                    .build();
            return data(send(request));
        }

        /**
         * 调用后台 POST 接口并返回 data 节点。
         */
        private JsonNode post(String path, Map<String, ?> body) throws Exception {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUri + path))
                    .header("token", adminToken())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(OBJECT_MAPPER.writeValueAsString(body)))
                    .build();
            return data(send(request));
        }

        /**
         * 调用无请求体的后台 PUT 接口并验证业务结果。
         */
        private JsonNode put(String path) throws Exception {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUri + path))
                    .header("token", adminToken())
                    .PUT(HttpRequest.BodyPublishers.noBody())
                    .build();
            return data(send(request));
        }

        /**
         * 调用清理接口；清理失败继续后续步骤，避免一个残留阻止其他资源释放。
         */
        private void delete(String path, Map<String, ?> body) {
            try {
                HttpRequest.BodyPublisher publisher = body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(OBJECT_MAPPER.writeValueAsString(body));
                HttpRequest request = HttpRequest.newBuilder(URI.create(baseUri + path))
                        .header("token", adminToken())
                        .header("Content-Type", "application/json")
                        .method("DELETE", publisher)
                        .build();
                send(request);
            } catch (Exception ignored) {
                // 测试清理必须继续处理其他临时资源，最终状态由外部审计确认。
            }
        }

        /**
         * 发送管理请求并验证 HTTP 与业务状态，错误响应保留完整上下文。
         */
        private JsonNode send(HttpRequest request) throws IOException, InterruptedException {
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new AssertionError("管理 API HTTP " + response.statusCode() + ": " + response.body());
            }
            return OBJECT_MAPPER.readTree(response.body());
        }

        /**
         * 提取 CommonResult.data，业务错误直接终止测试并保留响应。
         */
        private JsonNode data(JsonNode response) {
            if (response.path("code").asInt() != 0) {
                throw new AssertionError("管理 API 业务失败: " + response);
            }
            return response.path("data");
        }

        /** 返回显式配置的后台访问 Token。 */
        private String adminToken() {
            return required("gatewayAdminToken", "GATEWAY_ADMIN_TOKEN");
        }

        /**
         * 后台暂未提供 Project、Scenario 和 Capability 删除接口，验收夹具通过同一
         * 数据库连接按依赖逆序清理本轮 UUID 资源，且只按已记录主键删除。
         */
        private void cleanupCoreConfig() {
            String url = required("gatewayJdbcUrl", "AI_GATEWAY_DATASOURCE_URL");
            String username = required("gatewayJdbcUsername", "AI_GATEWAY_DATASOURCE_USERNAME");
            String password = required("gatewayJdbcPassword", "AI_GATEWAY_DATASOURCE_PASSWORD");
            try (Connection connection = DriverManager.getConnection(url, username, password)) {
                deleteById(connection, "ai_capability", capabilityId);
                deleteById(connection, "ai_scenario", scenarioId);
                deleteById(connection, "ai_project", projectId);
            } catch (Exception ex) {
                throw new AssertionError("四向协议临时核心配置清理失败，keyPrefix=" + keyPrefix, ex);
            }
        }

        /** 按已创建主键清理单个临时核心配置。 */
        private void deleteById(Connection connection, String table, Long id) throws Exception {
            if (id == null) {
                return;
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE id = ?")) {
                statement.setLong(1, id);
                statement.executeUpdate();
            }
        }

        /** 读取显式测试配置，缺失时拒绝运行有状态验收。 */
        private String required(String property, String environment) {
            String value = System.getProperty(property);
            if (value == null || value.isBlank()) {
                value = System.getenv(environment);
            }
            if (value == null || value.isBlank()) {
                throw new IllegalStateException("四向协议测试缺少配置：-D" + property + " 或 " + environment);
            }
            return value;
        }
    }
}
