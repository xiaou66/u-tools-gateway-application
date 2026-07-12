package com.ai.gateway.module.ai.mcp.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Gateway V1.0.0 MCP 协议与审计发布验收。
 *
 * <p>该测试只在 {@code -DgatewayMcpAcceptance=true} 时执行，并连接真实运行中的
 * Gateway、PostgreSQL 与本地 Fake 外部 MCP Server。显式开启后缺少后台 Token
 * 会直接失败，不会把发布门禁静默标记为跳过。</p>
 */
@EnabledIfSystemProperty(named = "gatewayMcpAcceptance", matches = "true")
class GatewayProtocolAcceptanceTest {
    /** JSON 序列化器。 */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    /** 原始协议请求 Client。 */
    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();
    /** MCP 请求超时。 */
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    /**
     * 一次隔离生命周期覆盖握手、鉴权、工具权限、调用和审计三态。
     */
    @Test
    void protocolAndAudit_shouldMeetInternalReleaseGate() throws Exception {
        GatewayAcceptanceDataFixture fixture = GatewayAcceptanceDataFixture.fromEnvironment();
        try (FakeDualTransportMcpServer external = FakeDualTransportMcpServer.start();
             GatewayAcceptanceDataFixture.AcceptanceScope scope = fixture.createIsolatedScope(external)) {
            assertRawProtocolLifecycle(scope);
            assertAuthenticationFailures(scope);
            try (McpSyncClient client = connect(scope.baseUri(), scope.plainToken())) {
                assertToolVisibility(client, scope);
                assertBuiltinAndExternalCalls(client, scope);
                assertUnknownAndForbiddenCalls(client, scope);
                assertResourceStatusChanges(client, scope);
                assertConnectionFailure(client, scope, external);
                assertAuditStatuses(scope);
                assertPermissionChange(client, scope);
                scope.disableToken();
                assertThrows(RuntimeException.class, client::listTools,
                        "Token 禁用后已建立 Session 的下一次请求必须失败");
            }
        }
    }

    /** 验证 initialize、Session、协议版本与 initialized 202。 */
    private void assertRawProtocolLifecycle(GatewayAcceptanceDataFixture.AcceptanceScope scope) throws Exception {
        HttpResponse<String> initialized = initialize(scope.baseUri(), scope.plainToken());
        assertEquals(200, initialized.statusCode());
        String sessionId = initialized.headers().firstValue("Mcp-Session-Id").orElse(null);
        assertNotNull(sessionId, "initialize 响应缺少 Mcp-Session-Id");
        JsonNode result = protocolJson(initialized.body()).path("result");
        assertFalse(result.path("protocolVersion").asText().isBlank(), "initialize 未返回协议版本");
        assertTrue(result.path("capabilities").has("tools"), "initialize 未声明 tools 能力");

        HttpResponse<String> notification = initializedNotification(
                scope.baseUri(), scope.plainToken(), sessionId);
        assertEquals(202, notification.statusCode(), "notifications/initialized 必须返回 202");
    }

    /** 验证无效和过期 Token 在会话建立前被拒绝。 */
    private void assertAuthenticationFailures(GatewayAcceptanceDataFixture.AcceptanceScope scope) throws Exception {
        assertEquals(401, initialize(scope.baseUri(), "uai_mcp_invalid").statusCode());
        assertEquals(401, initialize(scope.baseUri(), scope.expiredPlainToken()).statusCode());
    }

    /** 验证内置、可见外部和不可见外部工具边界。 */
    private void assertToolVisibility(
            McpSyncClient client, GatewayAcceptanceDataFixture.AcceptanceScope scope) {
        List<String> names = toolNames(client);
        assertTrue(names.contains("list_projects"), () -> "缺少内置工具，实际=" + names);
        assertTrue(names.contains("prepare_task_context"), () -> "缺少上下文工具，实际=" + names);
        assertTrue(names.contains(scope.exposedToolName()), () -> "缺少已授权外部工具，实际=" + names);
        assertFalse(names.contains(scope.hiddenToolName()), () -> "暴露了未绑定 Server 工具，实际=" + names);
    }

    /** 生成内置成功、内置失败与外部成功审计。 */
    private void assertBuiltinAndExternalCalls(
            McpSyncClient client, GatewayAcceptanceDataFixture.AcceptanceScope scope) {
        McpSchema.CallToolResult builtin = client.callTool(new McpSchema.CallToolRequest(
                "list_projects", Map.of("arg0", Map.of("clientType", "acceptance"))));
        assertFalse(Boolean.TRUE.equals(builtin.isError()));

        assertThrows(RuntimeException.class, () -> client.callTool(new McpSchema.CallToolRequest(
                "prepare_task_context", Map.of(
                        "arg0", Map.of("projectKey", "missing_project", "task", "验证失败审计",
                                "clientType", "acceptance")))));

        McpSchema.CallToolResult external = client.callTool(new McpSchema.CallToolRequest(
                scope.exposedToolName(), Map.of("value", "gateway-acceptance")));
        assertEquals("gateway-acceptance", ((McpSchema.TextContent) external.content().getFirst()).text());

        McpSchema.CallToolResult businessFailure = client.callTool(new McpSchema.CallToolRequest(
                scope.businessFailureToolName(), Map.of("value", "invalid")));
        assertTrue(Boolean.TRUE.equals(businessFailure.isError()), "外部业务失败必须返回 isError=true");
    }

    /** 验证 Project、Scenario、Capability 与 MCP Server 状态变化立即影响旧 Session。 */
    private void assertResourceStatusChanges(
            McpSyncClient client, GatewayAcceptanceDataFixture.AcceptanceScope scope) throws Exception {
        scope.updateCapabilityStatus(0);
        assertFalse(toolNames(client).contains(scope.exposedToolName()));
        scope.updateCapabilityStatus(1);
        assertTrue(toolNames(client).contains(scope.exposedToolName()));

        scope.updateServerStatus(0);
        assertFalse(toolNames(client).contains(scope.exposedToolName()));
        scope.updateServerStatus(1);
        assertTrue(toolNames(client).contains(scope.exposedToolName()));

        scope.updateScenarioStatus(0);
        assertThrows(RuntimeException.class, client::listTools);
        scope.updateScenarioStatus(1);
        assertTrue(toolNames(client).contains(scope.exposedToolName()));

        scope.updateProjectStatus(0);
        assertThrows(RuntimeException.class, client::listTools);
        scope.updateProjectStatus(1);
        assertTrue(toolNames(client).contains(scope.exposedToolName()));
    }

    /** 验证建连阶段失败记录 FAILED，与请求后断流 UNKNOWN 明确区分。 */
    private void assertConnectionFailure(
            McpSyncClient client,
            GatewayAcceptanceDataFixture.AcceptanceScope scope,
            FakeDualTransportMcpServer external) throws Exception {
        external.close();
        assertThrows(AssertionError.class, scope::syncVisibleServer);
        assertThrows(RuntimeException.class, () -> client.callTool(new McpSchema.CallToolRequest(
                scope.exposedToolName(), Map.of("value", "connection-failure"))));
    }

    /** 验证未知工具与外部断流结果未知都不会被当成成功。 */
    private void assertUnknownAndForbiddenCalls(
            McpSyncClient client, GatewayAcceptanceDataFixture.AcceptanceScope scope) {
        assertThrows(RuntimeException.class, () -> client.callTool(new McpSchema.CallToolRequest(
                "unknown_gateway_tool", Map.of())));
        assertThrows(RuntimeException.class, () -> client.callTool(new McpSchema.CallToolRequest(
                scope.unknownResultToolName(), Map.of("value", "do-not-retry"))));
    }

    /** 验证同一 Token 已落库 SUCCESS、FAILED 与 UNKNOWN。 */
    private void assertAuditStatuses(GatewayAcceptanceDataFixture.AcceptanceScope scope) throws Exception {
        List<GatewayAcceptanceDataFixture.AuditEvidence> rows = scope.auditRows();
        List<String> statuses = rows.stream().map(row -> row.outcome().status()).toList();
        assertTrue(statuses.contains("SUCCESS"), () -> "缺少 SUCCESS 审计，实际=" + statuses);
        assertTrue(statuses.contains("FAILED"), () -> "缺少 FAILED 审计，实际=" + statuses);
        assertTrue(statuses.contains("UNKNOWN"), () -> "缺少 UNKNOWN 审计，实际=" + statuses);
        assertTrue(rows.stream().allMatch(row -> row.identity().tokenId() != null));
        assertTrue(rows.stream().anyMatch(row -> scope.projectKey().equals(row.identity().projectKey())
                && scope.scenarioKey().equals(row.identity().scenarioKey())));
        assertTrue(rows.stream().anyMatch(row -> row.tool().serverKey() != null
                && row.tool().toolName().equals(scope.exposedToolName())
                && row.outcome().durationMs() != null));
        assertTrue(rows.stream().filter(row -> "FAILED".equals(row.outcome().status()))
                .anyMatch(row -> row.outcome().errorMessage() != null));
        assertTrue(rows.stream().filter(row -> "UNKNOWN".equals(row.outcome().status()))
                .anyMatch(row -> row.outcome().errorMessage() != null));
    }

    /** 验证解绑后当前 Session 立即收敛工具可见性和调用权限。 */
    private void assertPermissionChange(
            McpSyncClient client, GatewayAcceptanceDataFixture.AcceptanceScope scope) throws Exception {
        scope.unbindVisibleServer();
        assertFalse(toolNames(client).contains(scope.exposedToolName()));
        assertThrows(RuntimeException.class, () -> client.callTool(new McpSchema.CallToolRequest(
                scope.exposedToolName(), Map.of("value", "forbidden"))));
    }

    /** 创建真实 Streamable HTTP MCP SDK Client。 */
    private McpSyncClient connect(String baseUri, String token) {
        var transport = HttpClientStreamableHttpTransport.builder(baseUri)
                .endpoint("/mcp")
                .customizeRequest(builder -> builder.header("Authorization", "Bearer " + token))
                .build();
        McpSyncClient client = McpClient.sync(transport)
                .initializationTimeout(REQUEST_TIMEOUT)
                .requestTimeout(REQUEST_TIMEOUT)
                .build();
        client.initialize();
        return client;
    }

    /** 返回当前 Client 的工具名列表。 */
    private List<String> toolNames(McpSyncClient client) {
        return client.listTools().tools().stream().map(McpSchema.Tool::name).toList();
    }

    /** 发送原始 initialize 请求。 */
    private HttpResponse<String> initialize(String baseUri, String token) throws Exception {
        String body = """
                {"jsonrpc":"2.0","id":1,"method":"initialize","params":{
                  "protocolVersion":"2025-03-26","capabilities":{},
                  "clientInfo":{"name":"gateway-acceptance","version":"1.0.0"}}}
                """;
        return HTTP_CLIENT.send(protocolRequest(baseUri, token).POST(
                HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    /** 发送原始 initialized 通知。 */
    private HttpResponse<String> initializedNotification(
            String baseUri, String token, String sessionId) throws Exception {
        String body = "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}";
        HttpRequest request = protocolRequest(baseUri, token)
                .header("Mcp-Session-Id", sessionId)
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        return HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /** 创建 MCP JSON 请求公共头。 */
    private HttpRequest.Builder protocolRequest(String baseUri, String token) {
        return HttpRequest.newBuilder(URI.create(baseUri + "/mcp"))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream");
    }

    /** 解析 JSON 或 Streamable HTTP SSE 包装中的 data 行。 */
    private JsonNode protocolJson(String body) throws Exception {
        if (!body.startsWith("event:")) {
            return OBJECT_MAPPER.readTree(body);
        }
        String data = body.lines().filter(line -> line.startsWith("data:"))
                .map(line -> line.substring("data:".length()).trim()).findFirst()
                .orElseThrow(() -> new AssertionError("MCP SSE 响应缺少 data: " + body));
        return OBJECT_MAPPER.readTree(data);
    }
}
