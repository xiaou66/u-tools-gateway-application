/*
 * 业务定位：从真实 HTTP 边界验收首位管理员、RBAC、MCP Token 与用户禁用的完整生产主链。
 * 适用于发布前验证 Spring MVC、Sa-Token、Service、Mapper、Flyway 和事务协作，外部设施仅替换为嵌入式 PostgreSQL。
 */
package com.ai.gateway.integration;

import com.ai.gateway.AiGatewayApplication;
import com.ai.gateway.framework.common.pojo.CommonResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 系统身份、角色权限和凭据禁用的真实 HTTP 黑盒验收。 */
@SpringBootTest(classes = {AiGatewayApplication.class, SystemIdentityHttpAcceptanceTest.AcceptanceConfiguration.class},
        properties = {
                "ai-gateway.mcp.inbound.enabled=false",
                "ai-gateway.mcp.remote.sync-enabled=false",
                "spring.task.scheduling.enabled=false",
                "spring.autoconfigure.exclude="
                        + "org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration,"
                        + "org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration,"
                        + "org.redisson.spring.starter.RedissonAutoConfigurationV2"
        })
@AutoConfigureMockMvc(print = MockMvcPrint.NONE, printOnlyOnFailure = false)
class SystemIdentityHttpAcceptanceTest {
    /** 引导管理员用户名，密码不得包含该完整值。 */
    private static final String ADMIN_USERNAME = "acceptance.admin";
    /** 引导管理员展示名。 */
    private static final String ADMIN_DISPLAY_NAME = "验收管理员";
    /** 仅注入测试应用的引导临时密码。 */
    private static final String ADMIN_TEMPORARY_PASSWORD = "Bootstrap#4821";
    /** 引导管理员首次改密后的密码。 */
    private static final String ADMIN_PASSWORD = "Console#5932";
    /** 普通用户用户名。 */
    private static final String USERNAME = "acceptance.reader";
    /** 普通用户首次改密后的密码。 */
    private static final String USER_PASSWORD = "Reader#7043";
    /** 验证错误当前密码不会产生部分改密结果的测试值。 */
    private static final String WRONG_CURRENT_PASSWORD = "Wrong#8156";
    /** 控制台 Sa-Token 请求头。 */
    private static final String CONSOLE_TOKEN_HEADER = "token";
    /** MCP 标准认证请求头。 */
    private static final String AUTHORIZATION_HEADER = "Authorization";
    /** 测试项目主键。 */
    private static final long PROJECT_ID = 6001L;
    /** 测试场景主键。 */
    private static final long SCENARIO_ID = 6002L;
    /** 测试类独占的真实 PostgreSQL。 */
    private static final EmbeddedPostgres POSTGRES = startPostgres();

    /** 真实 Spring MVC 测试客户端。 */
    @Autowired private MockMvc mockMvc;
    /** 生产 Jackson 配置，用于构造和解析 HTTP JSON。 */
    @Autowired private ObjectMapper objectMapper;
    /** JDBC 只负责创建非目标 AI 配置夹具和验证事务最终状态。 */
    @Autowired private JdbcTemplate jdbc;

    /** 把完整生产应用的数据源和引导配置指向本测试专用值。 */
    @DynamicPropertySource
    static void applicationProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
        registry.add("ai-gateway.system.bootstrap-admin.username", () -> ADMIN_USERNAME);
        registry.add("ai-gateway.system.bootstrap-admin.display-name", () -> ADMIN_DISPLAY_NAME);
        registry.add("ai-gateway.system.bootstrap-admin.password", () -> ADMIN_TEMPORARY_PASSWORD);
    }

    /** 为自有 MCP Token 创建准备一个启用项目、默认场景和真实绑定关系。 */
    @BeforeEach
    void seedMcpConfiguration() {
        jdbc.update("INSERT INTO ai_project "
                        + "(id, key, name, display_name, default_scenario_key, status, create_time, update_time) "
                        + "VALUES (?, 'acceptance-project', '验收项目', '验收项目', 'acceptance-scene', 1, "
                        + "CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)", PROJECT_ID);
        jdbc.update("INSERT INTO ai_scenario "
                        + "(id, key, name, priority, status, create_time, update_time) "
                        + "VALUES (?, 'acceptance-scene', '验收场景', 0, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                SCENARIO_ID);
        jdbc.update("INSERT INTO ai_project_scenario_rel "
                        + "(project_id, scenario_id, create_time, update_time) "
                        + "VALUES (?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)", PROJECT_ID, SCENARIO_ID);
    }

    /**
     * 验收从空库引导到实时授权、双 Token 禁用和脱敏审计的唯一主链。
     */
    @Test
    void shouldCompleteIdentityAuthorizationAndCredentialRevocationThroughHttp() throws Exception {
        assertBootstrapAdminCreatedFromEmptyUserTable();
        Session admin = login(ADMIN_USERNAME, ADMIN_TEMPORARY_PASSWORD, true);
        assertBusinessCode(get("/admin/system/permissions/list"), admin.token(), 403);
        assertRejectedPasswordChangeIsAtomic(admin, ADMIN_PASSWORD);
        changePassword(admin.token(), ADMIN_TEMPORARY_PASSWORD, ADMIN_PASSWORD);

        PermissionIds permissions = loadPermissionIds(admin.token());
        Long roleId = createReaderRole(admin.token());
        replaceRolePermissions(admin.token(),
                new RolePermissionChange(roleId, 0, List.of(permissions.read())));
        CreatedUser user = createUser(admin.token());
        assignRole(admin.token(), user.id(), roleId);

        Session ordinary = login(USERNAME, user.temporaryPassword(), true);
        changePassword(ordinary.token(), user.temporaryPassword(), USER_PASSWORD);
        JsonNode userPage = assertBusinessCode(
                get("/admin/system/users/page?pageNo=1&pageSize=10"), ordinary.token(), 0);
        assertFalse(userPage.toString().contains("temporaryPassword"));
        assertFalse(userPage.toString().contains(user.temporaryPassword()));
        assertBusinessCode(updateDisplayNameRequest(user.id(), "未授权写入"), ordinary.token(), 403);

        replaceRolePermissions(admin.token(),
                new RolePermissionChange(roleId, 1, List.of(permissions.read(), permissions.update())));
        assertBusinessCode(updateDisplayNameRequest(user.id(), "权限即时生效"), ordinary.token(), 0);
        assertAuditFilterContracts(admin.token(), ordinary.token());

        CreatedMcpToken mcpToken = createMcpToken(ordinary.token());
        assertCredentialResponsesAreMetadataOnly(admin.token(), ordinary.token());
        assertMcpTokenAccepted(mcpToken.plainToken());

        disableUser(admin.token(), user.id());
        assertDisabledStateCommitted(user.id(), mcpToken.id());
        assertBusinessCode(get("/admin/system/users/page?pageNo=1&pageSize=10"), ordinary.token(), 401);
        assertMcpTokenRejected(mcpToken.plainToken());
        assertAuditEvidenceAndSensitiveDataBoundary(
                new AcceptanceSessions(admin, ordinary), user, mcpToken);
    }

    /** 验证 Flyway 后的空用户表只创建一名绑定 super_admin 的引导用户。 */
    private void assertBootstrapAdminCreatedFromEmptyUserTable() {
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM \"system_user\"", Integer.class));
        assertEquals(List.of("super_admin"), jdbc.queryForList("""
                SELECT role.code FROM system_role role
                JOIN system_user_role relation ON relation.role_id = role.id
                JOIN "system_user" user_account ON user_account.id = relation.user_id
                WHERE user_account.normalized_username = ?
                """, String.class, ADMIN_USERNAME));
    }

    /** 使用真实用户名密码登录并读取真实 Sa-Token。 */
    private Session login(String username, String password, boolean mustChangePassword) throws Exception {
        JsonNode data = assertBusinessCode(post("/admin/system/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", username, "password", password))), null, 0);
        assertEquals(mustChangePassword, data.path("mustChangePassword").asBoolean());
        String token = data.path("token").asText();
        assertFalse(token.isBlank());
        Long userId = requiredLong(data.path("user"), "id", "登录用户");
        return new Session(userId, token);
    }

    /** 通过真实自助接口完成首次改密。 */
    private void changePassword(String token, String currentPassword, String newPassword) throws Exception {
        assertBusinessCode(changePasswordRequest(currentPassword, newPassword), token, 0);
    }

    /** 错误当前密码必须失败，且密码状态与改密审计数量保持不变。 */
    private void assertRejectedPasswordChangeIsAtomic(Session session, String newPassword) throws Exception {
        PasswordState before = passwordState(session.userId());
        assertBusinessCode(changePasswordRequest(WRONG_CURRENT_PASSWORD, newPassword), session.token(), 400);
        PasswordState after = passwordState(session.userId());
        assertTrue(before.passwordHash().equals(after.passwordHash()), "失败改密不得改变密码摘要");
        assertEquals(before.forcePasswordChange(), after.forcePasswordChange(), "失败改密不得改变强制改密状态");
        assertEquals(before.auditCount(), after.auditCount(), "失败改密不得写入成功审计");
    }

    /** 构造真实个人改密 HTTP 请求，调用方决定期望业务码。 */
    private MockHttpServletRequestBuilder changePasswordRequest(String currentPassword, String newPassword)
            throws Exception {
        return put("/admin/system/auth/change-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("currentPassword", currentPassword, "newPassword", newPassword)));
    }

    /** 查询密码摘要、强制改密标记和成功改密审计数量的原子状态。 */
    private PasswordState passwordState(Long userId) {
        String passwordHash = jdbc.queryForObject(
                "SELECT password_hash FROM \"system_user\" WHERE id = ?", String.class, userId);
        Boolean forcePasswordChange = jdbc.queryForObject(
                "SELECT force_password_change FROM \"system_user\" WHERE id = ?", Boolean.class, userId);
        Integer auditCount = jdbc.queryForObject("SELECT COUNT(*) FROM system_operation_audit "
                        + "WHERE event_type = 'PASSWORD_CHANGED' AND target_id = ?", Integer.class, userId);
        return new PasswordState(passwordHash, forcePasswordChange, auditCount);
    }

    /** 从生产权限目录响应读取主链使用的固定权限主键。 */
    private PermissionIds loadPermissionIds(String adminToken) throws Exception {
        JsonNode data = assertBusinessCode(get("/admin/system/permissions/list"), adminToken, 0);
        return new PermissionIds(permissionId(data, "system:user:read"), permissionId(data, "system:user:update"));
    }

    /** 创建自定义只读角色。 */
    private Long createReaderRole(String token) throws Exception {
        JsonNode data = assertBusinessCode(post("/admin/system/roles/create")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("code", "acceptance_reader", "name", "验收读者",
                        "description", "用于 HTTP 主链验收", "enabled", true))), token, 0);
        return data.asLong();
    }

    /** 使用乐观锁整体替换角色权限。 */
    private void replaceRolePermissions(String token, RolePermissionChange change) throws Exception {
        assertBusinessCode(put("/admin/system/roles/permissions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("id", change.roleId(), "authorizationVersion", change.version(),
                        "permissionIds", change.permissionIds()))), token, 0);
    }

    /** 创建不预置角色的普通用户，确保后续角色分配有独立审计证据。 */
    private CreatedUser createUser(String token) throws Exception {
        return createUser(token, new UserCreateFixture(USERNAME, "验收普通用户", List.of()));
    }

    /** 按验收夹具创建用户，复用真实创建接口并读取一次性临时密码。 */
    private CreatedUser createUser(String token, UserCreateFixture fixture) throws Exception {
        JsonNode data = assertBusinessCode(post("/admin/system/users/create")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", fixture.username(), "displayName", fixture.displayName(),
                        "enabled", true, "roleIds", fixture.roleIds()))), token, 0);
        String temporaryPassword = data.path("temporaryPassword").asText();
        assertFalse(temporaryPassword.isBlank());
        return new CreatedUser(data.path("id").asLong(), temporaryPassword);
    }

    /** 验证审计员默认可读取事件与用户选项，普通业务角色不可访问。 */
    private void assertAuditFilterContracts(String adminToken, String ordinaryToken) throws Exception {
        Long auditorRoleId = jdbc.queryForObject(
                "SELECT id FROM system_role WHERE normalized_code = 'auditor'", Long.class);
        CreatedUser auditorUser = createUser(adminToken,
                new UserCreateFixture("acceptance.auditor", "验收审计员", List.of(auditorRoleId)));
        Session auditor = login("acceptance.auditor", auditorUser.temporaryPassword(), true);
        changePassword(auditor.token(), auditorUser.temporaryPassword(), "Auditor#9264");

        JsonNode eventOptions = assertBusinessCode(
                get("/admin/system/audit-logs/event-options"), auditor.token(), 0);
        assertTrue(eventOptions.toString().contains("PASSWORD_CHANGED"));
        assertTrue(eventOptions.toString().contains("修改密码"));

        JsonNode userOptions = assertBusinessCode(
                get("/admin/system/users/options?pageNo=1&pageSize=20&keyword=acceptance"), auditor.token(), 0);
        JsonNode firstOption = userOptions.path("list").get(0);
        assertNotNull(firstOption);
        assertEquals(3, firstOption.size());
        assertTrue(firstOption.has("id"));
        assertTrue(firstOption.has("username"));
        assertTrue(firstOption.has("displayName"));

        assertBusinessCode(get("/admin/system/users/options?pageNo=1&pageSize=20"), ordinaryToken, 403);
        assertBusinessCode(get("/admin/system/audit-logs/event-options"), ordinaryToken, 403);
    }

    /** 把自定义角色显式分配给普通用户。 */
    private void assignRole(String token, Long userId, Long roleId) throws Exception {
        assertBusinessCode(put("/admin/system/users/roles")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("id", userId, "authorizationVersion", 0,
                        "roleIds", List.of(roleId)))), token, 0);
    }

    /** 构造需要 system:user:update 的写请求。 */
    private MockHttpServletRequestBuilder updateDisplayNameRequest(Long userId, String displayName) throws Exception {
        return put("/admin/system/users/update")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("id", userId, "displayName", displayName)));
    }

    /** 通过普通用户自有接口创建仅展示一次明文的 MCP Token。 */
    private CreatedMcpToken createMcpToken(String token) throws Exception {
        JsonNode data = assertBusinessCode(post("/app/ai/mcp-tokens/create")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("name", "验收客户端", "projectId", PROJECT_ID,
                        "scenarioId", SCENARIO_ID))), token, 0);
        String plainToken = data.path("plainToken").asText();
        assertTrue(plainToken.startsWith("uai_mcp_"));
        return new CreatedMcpToken(data.path("id").asLong(), plainToken);
    }

    /** 验证自有与全局查询响应都不定义明文或哈希字段。 */
    private void assertCredentialResponsesAreMetadataOnly(String adminToken, String userToken) throws Exception {
        String ownResponse = perform(get("/app/ai/mcp-tokens/list"), userToken);
        String allResponse = perform(get("/admin/ai/mcp-tokens/page-all?pageNo=1&pageSize=10"), adminToken);
        assertSensitiveFieldsAbsent(ownResponse);
        assertSensitiveFieldsAbsent(allResponse);
    }

    /** 使用生产 MCP Bearer 拦截器验证新 Token 当前可用。 */
    private void assertMcpTokenAccepted(String plainToken) throws Exception {
        String body = mockMvc.perform(get("/mcp/acceptance")
                        .header(AUTHORIZATION_HEADER, "Bearer " + plainToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        int actualCode = requiredInteger(objectMapper.readTree(body), "code", "MCP 探针 CommonResult");
        assertEquals(0, actualCode, "MCP 探针 CommonResult.code 与预期不符");
    }

    /** 通过真实后台状态接口禁用普通用户。 */
    private void disableUser(String adminToken, Long userId) throws Exception {
        assertBusinessCode(put("/admin/system/users/update-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("id", userId, "enabled", false))), adminToken, 0);
    }

    /** 验证用户与其全部 MCP Token 已在同一业务提交中变为禁用。 */
    private void assertDisabledStateCommitted(Long userId, Long tokenId) {
        assertEquals(false, jdbc.queryForObject(
                "SELECT enabled FROM \"system_user\" WHERE id = ?", Boolean.class, userId));
        assertEquals(0, jdbc.queryForObject(
                "SELECT status FROM ai_mcp_access_token WHERE id = ?", Integer.class, tokenId));
        assertEquals(1, jdbc.queryForObject("SELECT CAST(change_summary::jsonb ->> 'affectedTokenCount' AS INTEGER) "
                        + "FROM system_operation_audit WHERE event_type = 'USER_STATUS_CHANGED' AND target_id = ?",
                Integer.class, userId));
    }

    /** 用户禁用后，原 MCP Token 的下一次协议保护请求必须被生产拦截器拒绝。 */
    private void assertMcpTokenRejected(String plainToken) throws Exception {
        JsonNode response = objectMapper.readTree(mockMvc.perform(get("/mcp/acceptance")
                        .header(AUTHORIZATION_HEADER, "Bearer " + plainToken))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString());
        JsonNode error = response.get("error");
        assertNotNull(error, "MCP JSON-RPC error 字段缺失");
        int actualCode = requiredInteger(error, "code", "MCP JSON-RPC error");
        assertEquals(-32001, actualCode, "MCP JSON-RPC error.code 与预期不符");
    }

    /** 验证主链审计齐全，并且响应及持久化审计均不含任何本轮敏感值。 */
    private void assertAuditEvidenceAndSensitiveDataBoundary(
            AcceptanceSessions sessions, CreatedUser user, CreatedMcpToken mcpToken) throws Exception {
        String response = perform(
                get("/admin/system/audit-logs/page?pageNo=1&pageSize=100"), sessions.admin().token());
        JsonNode records = objectMapper.readTree(response).path("data").path("list");
        records.forEach(record -> assertNotNull(record.get("eventName"), "审计分页缺少 eventName"));
        Set<String> eventTypes = new HashSet<>();
        records.forEach(record -> eventTypes.add(record.path("eventType").asText()));
        assertTrue(eventTypes.containsAll(Set.of("LOGIN_SUCCEEDED", "PASSWORD_CHANGED", "USER_CREATED",
                "ROLE_CREATED", "ROLE_PERMISSIONS_CHANGED", "USER_ROLES_CHANGED", "USER_STATUS_CHANGED")));
        assertEquals(1, auditEventCount(records, "PASSWORD_CHANGED", sessions.admin().userId()),
                "管理员成功改密审计必须恰好一条");
        assertEquals(1, auditEventCount(records, "PASSWORD_CHANGED", sessions.user().userId()),
                "普通用户成功改密审计必须恰好一条");

        String tokenHash = jdbc.queryForObject(
                "SELECT token_hash FROM ai_mcp_access_token WHERE id = ?", String.class, mcpToken.id());
        String persistedAudit = String.join("\n", jdbc.queryForList(
                "SELECT CONCAT_WS('|', change_summary, error_summary, target_display_snapshot) "
                        + "FROM system_operation_audit", String.class));
        assertNoSensitiveValue(response, user.temporaryPassword(), mcpToken.plainToken(), tokenHash);
        assertNoSensitiveValue(persistedAudit, ADMIN_TEMPORARY_PASSWORD, ADMIN_PASSWORD, USER_PASSWORD,
                user.temporaryPassword(), mcpToken.plainToken(), tokenHash,
                sessions.admin().token(), sessions.user().token());
        assertSensitiveFieldsAbsent(response);
    }

    /** 按事件码和目标用户精确统计 HTTP 审计查询结果。 */
    private long auditEventCount(JsonNode records, String eventType, Long targetId) {
        long count = 0;
        for (JsonNode record : records) {
            if (eventType.equals(record.path("eventType").asText())
                    && targetId.equals(record.path("targetId").asLong())) {
                count++;
            }
        }
        return count;
    }

    /** 运行管理端请求并断言 HTTP 200 与指定 CommonResult 业务码。 */
    private JsonNode assertBusinessCode(MockHttpServletRequestBuilder request, String token, int expectedCode)
            throws Exception {
        String body = perform(request, token);
        JsonNode response = objectMapper.readTree(body);
        int actualCode = requiredInteger(response, "code", "CommonResult");
        assertEquals(expectedCode, actualCode, "CommonResult.code 与预期不符");
        return response.path("data");
    }

    /** 要求指定 JSON 字段存在、非空、为整数且可安全转换为 int。 */
    private int requiredInteger(JsonNode object, String fieldName, String context) {
        JsonNode value = object.get(fieldName);
        assertNotNull(value, context + "." + fieldName + " 字段缺失");
        assertFalse(value.isNull(), context + "." + fieldName + " 不能为 null");
        assertTrue(value.isIntegralNumber(), context + "." + fieldName + " 必须为整型");
        assertTrue(value.canConvertToInt(), context + "." + fieldName + " 超出 int 范围");
        return value.intValue();
    }

    /** 要求指定 JSON 字段存在、非空、为整数且可安全转换为 long。 */
    private Long requiredLong(JsonNode object, String fieldName, String context) {
        JsonNode value = object.get(fieldName);
        assertNotNull(value, context + "." + fieldName + " 字段缺失");
        assertFalse(value.isNull(), context + "." + fieldName + " 不能为 null");
        assertTrue(value.isIntegralNumber(), context + "." + fieldName + " 必须为整型");
        assertTrue(value.canConvertToLong(), context + "." + fieldName + " 超出 long 范围");
        return value.longValue();
    }

    /** 执行管理或应用 HTTP 请求，所有业务结果均要求 HTTP 状态为 200。 */
    private String perform(MockHttpServletRequestBuilder request, String token) throws Exception {
        if (token != null) {
            request.header(CONSOLE_TOKEN_HEADER, token);
        }
        return mockMvc.perform(request.accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    /** 序列化结构化请求体，禁止手工拼接含凭据的 JSON。 */
    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    /** 从固定权限目录定位权限主键，缺失时显式失败。 */
    private Long permissionId(JsonNode permissions, String code) {
        for (JsonNode permission : permissions) {
            if (code.equals(permission.path("code").asText())) {
                return permission.path("id").asLong();
            }
        }
        throw new AssertionError("权限目录缺少 " + code);
    }

    /** 响应对象模型不允许出现凭据字段名。 */
    private void assertSensitiveFieldsAbsent(String response) {
        assertFalse(response.contains("plainToken"), "响应不得包含 plainToken 字段");
        assertFalse(response.contains("tokenHash"), "响应不得包含 tokenHash 字段");
        assertFalse(response.contains("passwordHash"), "响应不得包含 passwordHash 字段");
    }

    /** 审计文本不得包含任何非空敏感值。 */
    private void assertNoSensitiveValue(String text, String... sensitiveValues) {
        assertNotNull(text);
        for (String sensitiveValue : sensitiveValues) {
            assertFalse(text.contains(sensitiveValue), "审计或查询响应包含敏感值");
        }
    }

    /** 停止测试 PostgreSQL。 */
    @AfterAll
    static void closePostgres() throws IOException {
        POSTGRES.close();
    }

    /** 启动 PostgreSQL，外部基础设施失败时直接终止测试。 */
    private static EmbeddedPostgres startPostgres() {
        try {
            return EmbeddedPostgres.start();
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    /** 只添加生产 MCP 拦截器保护的 HTTP 探针，不替换任何认证或业务实现。 */
    @TestConfiguration(proxyBeanMethods = false)
    @Import(McpAcceptanceProbeController.class)
    static class AcceptanceConfiguration {
    }

    /** 提供 MCP Token 校验成功后的最小响应，认证失败在到达此处前由生产拦截器处理。 */
    @RestController
    @RequestMapping("/mcp/acceptance")
    static class McpAcceptanceProbeController {
        /** 返回探针成功结果。 */
        @GetMapping
        CommonResult<Boolean> probe() {
            return CommonResult.success(true);
        }
    }

    /** 控制台登录态。 */
    private record Session(Long userId, String token) {
    }

    /** 普通用户创建结果，临时密码只在当前测试实例内存中保存。 */
    private record CreatedUser(Long id, String temporaryPassword) {
    }

    /** 用户创建夹具，避免验收辅助方法暴露过多位置参数。 */
    private record UserCreateFixture(String username, String displayName, List<Long> roleIds) {
    }

    /** MCP Token 创建结果，明文只在当前测试实例内存中保存。 */
    private record CreatedMcpToken(Long id, String plainToken) {
    }

    /** 验收主链使用的固定权限主键。 */
    private record PermissionIds(Long read, Long update) {
    }

    /** 角色权限整体替换参数，避免辅助方法暴露过多位置参数。 */
    private record RolePermissionChange(Long roleId, int version, List<Long> permissionIds) {
    }

    /** 主链创建的两个独立控制台会话，用于精确审计和敏感值验证。 */
    private record AcceptanceSessions(Session admin, Session user) {
    }

    /** 密码相关持久化状态，用于证明失败改密没有部分提交。 */
    private record PasswordState(String passwordHash, Boolean forcePasswordChange, Integer auditCount) {
    }
}
