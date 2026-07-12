package com.ai.gateway.module.ai.mcp.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Gateway 发布验收数据夹具。
 *
 * <p>夹具只通过管理 API 创建业务资源，并记录本轮生成的全部主键。由于当前后台
 * 尚未提供 Project、Scenario 与 Capability 删除接口，关闭时通过验收环境数据库
 * 连接按已记录主键逆序清理，绝不扫描或覆盖既有数据。</p>
 */
final class GatewayAcceptanceDataFixture {
    /** JSON 序列化器。 */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    /** 管理 API HTTP Client。 */
    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();

    /** Gateway 根地址。 */
    private final String baseUri;
    /** 后台访问 Token。 */
    private final String adminToken;
    /** 验收数据库 JDBC 地址。 */
    private final String jdbcUrl;
    /** 验收数据库用户名。 */
    private final String jdbcUsername;
    /** 验收数据库密码。 */
    private final String jdbcPassword;

    /** 从系统属性和环境变量创建显式验收夹具。 */
    static GatewayAcceptanceDataFixture fromEnvironment() {
        return new GatewayAcceptanceDataFixture();
    }

    /** 创建已校验配置的夹具。 */
    private GatewayAcceptanceDataFixture() {
        this.baseUri = configured("gatewayMcpBaseUri", "GATEWAY_BASE_URL", "http://127.0.0.1:8080");
        this.adminToken = required("gatewayAdminToken", "GATEWAY_ADMIN_TOKEN");
        this.jdbcUrl = required("gatewayJdbcUrl", "AI_GATEWAY_DATASOURCE_URL");
        this.jdbcUsername = required("gatewayJdbcUsername", "AI_GATEWAY_DATASOURCE_USERNAME");
        this.jdbcPassword = required("gatewayJdbcPassword", "AI_GATEWAY_DATASOURCE_PASSWORD");
    }

    /** 创建独立 Project、Scenario、Capability、Server、关系和 Token。 */
    AcceptanceScope createIsolatedScope(FakeDualTransportMcpServer external) throws Exception {
        AcceptanceScope scope = new AcceptanceScope();
        try {
            scope.create(external);
            return scope;
        } catch (Exception ex) {
            scope.close();
            throw ex;
        }
    }

    /** 本轮隔离验收资源及其可操作生命周期。 */
    final class AcceptanceScope implements AutoCloseable {
        /** 本轮唯一键前缀。 */
        private final String keyPrefix = "accept_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        /** 清理失败信息。 */
        private final List<Throwable> cleanupFailures = new ArrayList<>();
        /** Project ID。 */
        private Long projectId;
        /** Scenario ID。 */
        private Long scenarioId;
        /** Capability ID。 */
        private Long capabilityId;
        /** 可见 MCP Server ID。 */
        private Long serverId;
        /** 不可见 MCP Server ID。 */
        private Long hiddenServerId;
        /** 有效 Token ID。 */
        private Long tokenId;
        /** 过期 Token ID。 */
        private Long expiredTokenId;
        /** 有效 Token 明文。 */
        private String plainToken;
        /** 过期 Token 明文。 */
        private String expiredPlainToken;
        /** 可见 Server 当前是否仍绑定。 */
        private boolean serverBound;

        /** 按依赖顺序创建隔离资源。 */
        private void create(FakeDualTransportMcpServer external) throws Exception {
            scenarioId = createScenario();
            projectId = createProject();
            post("/admin/ai/projects/scenarios/bind", Map.of(
                    "projectId", projectId, "scenarioId", scenarioId));
            capabilityId = createCapability();
            post("/admin/ai/scenarios/capabilities/bind", Map.of(
                    "scenarioId", scenarioId, "capabilityId", capabilityId, "priority", 100));
            serverId = createServer("visible", external.endpoint(FakeDualTransportMcpServer.Transport.STREAMABLE_HTTP));
            hiddenServerId = createServer("hidden", external.endpoint(FakeDualTransportMcpServer.Transport.STREAMABLE_HTTP));
            bindVisibleServer();
            JsonNode activeToken = createToken("协议验收有效 Token", null);
            tokenId = activeToken.path("id").longValue();
            plainToken = activeToken.path("plainToken").textValue();
            JsonNode expiredToken = createToken("协议验收过期 Token", LocalDateTime.now().minusMinutes(1));
            expiredTokenId = expiredToken.path("id").longValue();
            expiredPlainToken = expiredToken.path("plainToken").textValue();
        }

        /** 创建临时 Scenario。 */
        private Long createScenario() throws Exception {
            return post("/admin/ai/scenarios/create", Map.of(
                    "key", scenarioKey(), "name", "协议验收场景", "priority", 100,
                    "tagNames", List.of(), "techStackNames", List.of())).longValue();
        }

        /** 创建临时 Project，并声明本轮 Scenario 为默认值。 */
        private Long createProject() throws Exception {
            return post("/admin/ai/projects/create", Map.of(
                    "key", projectKey(), "name", "协议验收项目", "defaultScenarioKey", scenarioKey(),
                    "tagNames", List.of(), "techStackNames", List.of())).longValue();
        }

        /** 创建临时 Capability。 */
        private Long createCapability() throws Exception {
            return post("/admin/ai/capabilities/create", Map.of(
                    "key", capabilityKey(), "name", "协议验收能力", "riskLevel", "low",
                    "tagNames", List.of(), "techStackNames", List.of())).longValue();
        }

        /** 创建并同步单个 Streamable HTTP MCP Server。 */
        private Long createServer(String suffix, String endpoint) throws Exception {
            return post("/admin/ai/mcp-servers/create", Map.of(
                    "key", keyPrefix + "_" + suffix, "name", "协议验收 " + suffix,
                    "transport", "STREAMABLE_HTTP", "endpoint", endpoint, "riskLevel", "low")).longValue();
        }

        /** 创建有效或已过期 Token。 */
        private JsonNode createToken(String name, LocalDateTime expiresAt) throws Exception {
            Map<String, Object> body = new java.util.LinkedHashMap<>();
            body.put("name", name);
            body.put("projectId", projectId);
            body.put("scenarioId", scenarioId);
            if (expiresAt != null) {
                body.put("expiresAt", expiresAt.toString());
            }
            return post("/app/ai/mcp-tokens/create", body);
        }

        /** 绑定本轮可见 Server。 */
        void bindVisibleServer() throws Exception {
            post("/admin/ai/capabilities/resources/bind", Map.of(
                    "capabilityId", capabilityId, "resourceType", "MCP_SERVER", "resourceId", serverId));
            serverBound = true;
        }

        /** 解绑可见 Server，用于验证配置变化立即收敛权限。 */
        void unbindVisibleServer() throws Exception {
            deleteRequired("/admin/ai/capabilities/resources/unbind", Map.of(
                    "capabilityId", capabilityId, "resourceType", "MCP_SERVER", "resourceId", serverId));
            serverBound = false;
        }

        /** 禁用有效 Token。 */
        void disableToken() throws Exception {
            put("/app/ai/mcp-tokens/disable?id=" + tokenId);
        }

        /** 更新 Project 状态。 */
        void updateProjectStatus(int status) throws Exception {
            updateStatus("/admin/ai/projects/update-status", projectId, status);
        }

        /** 更新 Scenario 状态。 */
        void updateScenarioStatus(int status) throws Exception {
            updateStatus("/admin/ai/scenarios/update-status", scenarioId, status);
        }

        /** 更新 Capability 状态。 */
        void updateCapabilityStatus(int status) throws Exception {
            updateStatus("/admin/ai/capabilities/update-status", capabilityId, status);
        }

        /** 更新可见 MCP Server 状态。 */
        void updateServerStatus(int status) throws Exception {
            updateStatus("/admin/ai/mcp-servers/update-status", serverId, status);
        }

        /** 重新同步可见 Server 工具快照。 */
        void syncVisibleServer() throws Exception {
            post("/admin/ai/mcp-servers/sync-tools?serverId=" + serverId, Map.of());
        }

        /** 直接从验收数据库读取本轮 Token 的审计证据。 */
        List<AuditEvidence> auditRows() throws Exception {
            String sql = """
                    SELECT token_id, result_status, project_key, scenario_key, server_key, tool_name,
                           duration_ms, error_message
                    FROM ai_mcp_audit_log WHERE token_id = ? ORDER BY id
                    """;
            try (Connection connection = DriverManager.getConnection(jdbcUrl, jdbcUsername, jdbcPassword);
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, tokenId);
                try (var result = statement.executeQuery()) {
                    List<AuditEvidence> rows = new ArrayList<>();
                    while (result.next()) {
                        rows.add(new AuditEvidence(
                                new AuditIdentity(result.getLong("token_id"), result.getString("project_key"),
                                        result.getString("scenario_key")),
                                new ToolIdentity(result.getString("server_key"), result.getString("tool_name")),
                                new AuditOutcome(result.getString("result_status"),
                                        result.getObject("duration_ms", Long.class), result.getString("error_message"))));
                    }
                    return List.copyOf(rows);
                }
            }
        }

        /** 返回有效 Token 明文。 */
        String plainToken() {
            return plainToken;
        }

        /** 返回过期 Token 明文。 */
        String expiredPlainToken() {
            return expiredPlainToken;
        }

        /** 返回 Project 稳定标识。 */
        String projectKey() {
            return keyPrefix + "_project";
        }

        /** 返回 Scenario 稳定标识。 */
        String scenarioKey() {
            return keyPrefix + "_scenario";
        }

        /** 返回 Capability 稳定标识。 */
        String capabilityKey() {
            return keyPrefix + "_capability";
        }

        /** 返回可见外部 echo 工具名。 */
        String exposedToolName() {
            return keyPrefix + "_visible.echo";
        }

        /** 返回会制造结果未知的外部工具名。 */
        String unknownResultToolName() {
            return keyPrefix + "_visible.unknown_result";
        }

        /** 返回外部业务失败工具名。 */
        String businessFailureToolName() {
            return keyPrefix + "_visible.business_failure";
        }

        /** 返回未绑定 Server 的工具名。 */
        String hiddenToolName() {
            return keyPrefix + "_hidden.echo";
        }

        /** 返回 Gateway 根地址。 */
        String baseUri() {
            return baseUri;
        }

        /** 按依赖逆序清理所有临时资源。 */
        @Override
        public void close() {
            if (serverBound) {
                cleanupApi(() -> deleteRequired("/admin/ai/capabilities/resources/unbind", Map.of(
                        "capabilityId", capabilityId, "resourceType", "MCP_SERVER", "resourceId", serverId)));
            }
            cleanupScenarioCapability();
            cleanupProjectScenario();
            cleanupById("/admin/ai/mcp-servers/delete?id=", serverId);
            cleanupById("/admin/ai/mcp-servers/delete?id=", hiddenServerId);
            cleanupById("/app/ai/mcp-tokens/delete?id=", tokenId);
            cleanupById("/app/ai/mcp-tokens/delete?id=", expiredTokenId);
            cleanupDatabase();
            if (!cleanupFailures.isEmpty()) {
                AssertionError error = new AssertionError("验收资源清理失败，keyPrefix=" + keyPrefix);
                cleanupFailures.forEach(error::addSuppressed);
                throw error;
            }
        }

        /** 执行单步 API 清理并保留失败，确保后续资源仍继续释放。 */
        private void cleanupApi(CheckedAction action) {
            try {
                action.run();
            } catch (Exception ex) {
                cleanupFailures.add(ex);
            }
        }

        /** 主键完整时清理 Scenario-Capability 关系。 */
        private void cleanupScenarioCapability() {
            if (scenarioId == null || capabilityId == null) {
                return;
            }
            cleanupApi(() -> deleteRequired("/admin/ai/scenarios/capabilities/unbind?scenarioId="
                    + scenarioId + "&capabilityId=" + capabilityId, null));
        }

        /** 主键完整时清理 Project-Scenario 关系。 */
        private void cleanupProjectScenario() {
            if (projectId == null || scenarioId == null) {
                return;
            }
            cleanupApi(() -> deleteRequired("/admin/ai/projects/scenarios/unbind?projectId="
                    + projectId + "&scenarioId=" + scenarioId, null));
        }

        /** 主键存在时调用单资源删除接口。 */
        private void cleanupById(String prefix, Long id) {
            if (id != null) {
                cleanupApi(() -> deleteRequired(prefix + id, null));
            }
        }

        /** 清理审计与后台尚无删除接口的核心配置。 */
        private void cleanupDatabase() {
            try (Connection connection = DriverManager.getConnection(jdbcUrl, jdbcUsername, jdbcPassword)) {
                deleteById(connection, new DeleteTarget("ai_mcp_audit_log", "token_id", tokenId));
                deleteById(connection, new DeleteTarget("ai_capability", "id", capabilityId));
                deleteById(connection, new DeleteTarget("ai_scenario", "id", scenarioId));
                deleteById(connection, new DeleteTarget("ai_project", "id", projectId));
            } catch (Exception ex) {
                cleanupFailures.add(ex);
            }
        }
    }

    /** 调用后台 GET 接口并返回 data。 */
    private JsonNode get(String path) throws Exception {
        HttpRequest request = request(path).GET().build();
        return data(send(request));
    }

    /** 调用后台 POST 接口并返回 data。 */
    private JsonNode post(String path, Map<String, ?> body) throws Exception {
        HttpRequest request = request(path)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(OBJECT_MAPPER.writeValueAsString(body)))
                .build();
        return data(send(request));
    }

    /** 调用无请求体 PUT 接口。 */
    private JsonNode put(String path) throws Exception {
        return data(send(request(path).PUT(HttpRequest.BodyPublishers.noBody()).build()));
    }

    /** 调用通用状态更新接口。 */
    private void updateStatus(String path, Long id, int status) throws Exception {
        HttpRequest request = request(path).header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(
                        OBJECT_MAPPER.writeValueAsString(Map.of("id", id, "status", status))))
                .build();
        data(send(request));
    }

    /** 调用必须成功的 DELETE 接口。 */
    private void deleteRequired(String path, Map<String, ?> body) throws Exception {
        HttpRequest.BodyPublisher publisher = body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(OBJECT_MAPPER.writeValueAsString(body));
        HttpRequest request = request(path).header("Content-Type", "application/json")
                .method("DELETE", publisher).build();
        data(send(request));
    }

    /** 创建带后台 Token 的请求。 */
    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(baseUri + path)).header("token", adminToken);
    }

    /** 发送管理请求并验证 HTTP 状态。 */
    private JsonNode send(HttpRequest request) throws IOException, InterruptedException {
        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new AssertionError("管理 API HTTP " + response.statusCode() + ": " + response.body());
        }
        return OBJECT_MAPPER.readTree(response.body());
    }

    /** 提取统一响应 data，业务错误直接失败。 */
    private JsonNode data(JsonNode response) {
        if (response.path("code").asInt() != 0) {
            throw new AssertionError("管理 API 业务失败: " + response);
        }
        return response.path("data");
    }

    /** 使用参数化条件按本轮主键清理数据。 */
    private static void deleteById(Connection connection, DeleteTarget target) throws Exception {
        if (target.id() == null) {
            return;
        }
        String sql = "DELETE FROM " + target.table() + " WHERE " + target.column() + " = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, target.id());
            statement.executeUpdate();
        }
    }

    /** 读取系统属性、环境变量或明确默认值。 */
    private static String configured(String property, String environment, String defaultValue) {
        String propertyValue = System.getProperty(property);
        if (propertyValue != null && !propertyValue.isBlank()) {
            return propertyValue;
        }
        String environmentValue = System.getenv(environment);
        return environmentValue == null || environmentValue.isBlank() ? defaultValue : environmentValue;
    }

    /** 读取显式必需配置，缺失时提供可执行的错误说明。 */
    private static String required(String property, String environment) {
        String value = configured(property, environment, "");
        if (value.isBlank()) {
            throw new IllegalStateException("显式协议验收缺少配置：-D" + property + " 或 " + environment);
        }
        return value;
    }

    /** 可抛异常的清理动作。 */
    @FunctionalInterface
    private interface CheckedAction {
        /** 执行清理动作。 */
        void run() throws Exception;
    }

    /** 单条参数化清理目标。 */
    private record DeleteTarget(String table, String column, Long id) {
    }

    /** 数据库审计验收所需的完整证据字段。 */
    record AuditEvidence(AuditIdentity identity, ToolIdentity tool, AuditOutcome outcome) {
    }

    /** 审计中的 Project 与 Scenario 定位。 */
    record AuditIdentity(Long tokenId, String projectKey, String scenarioKey) {
    }

    /** 审计中的 Server 与 Tool 定位。 */
    record ToolIdentity(String serverKey, String toolName) {
    }

    /** 审计结果、耗时与错误摘要。 */
    record AuditOutcome(String status, Long durationMs, String errorMessage) {
    }
}
