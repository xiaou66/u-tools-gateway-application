/*
 * 业务定位：在真实 PostgreSQL、Mapper、Spring 事件和事务中验证用户禁用与 MCP Token 撤销的一致性。
 */
package com.ai.gateway.integration;

import com.ai.gateway.module.ai.mcp.token.event.SystemUserDisabledEventListener;
import com.ai.gateway.module.ai.mcp.token.service.AiMcpAccessTokenServiceImpl;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryMapper;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.UserSummaryRow;
import com.ai.gateway.module.system.api.user.event.SystemUserDisabledEvent;
import com.ai.gateway.module.system.audit.service.SystemAuditRepository;
import com.ai.gateway.module.system.audit.service.SystemAuditServiceImpl;
import com.ai.gateway.module.system.auth.support.SystemAuthSessionManager;
import com.ai.gateway.module.system.auth.support.SystemPasswordService;
import com.ai.gateway.module.system.permission.service.SystemAuthorizationQueryService;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserUpdateStatusReqVO;
import com.ai.gateway.module.system.user.service.SystemUserManagementRepository;
import com.ai.gateway.module.system.user.service.SystemUserService;
import com.ai.gateway.module.system.user.service.SystemUserServiceImpl;
import com.ai.gateway.module.system.user.support.SystemAfterCommitExecutor;
import com.ai.gateway.starter.mybatis.MybatisAutoConfiguration;
import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.annotation.MapperScan;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.JdbcTemplateAutoConfiguration;
import org.springframework.boot.autoconfigure.transaction.TransactionAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

/** 用户禁用跨模块事务集成测试。 */
@SpringBootTest(classes = SystemUserDisabledTransactionIntegrationTest.TestApplication.class,
        properties = "mybatis-plus.mapper-locations=classpath*:/com/ai/gateway/**/*.xml")
class SystemUserDisabledTransactionIntegrationTest {
    /** 测试类独占的真实 PostgreSQL。 */
    private static final EmbeddedPostgres POSTGRES = startPostgres();
    /** 真实用户服务。 */
    @Autowired private SystemUserService userService;
    /** JDBC 只负责构造夹具与读取最终提交状态。 */
    @Autowired private JdbcTemplate jdbc;
    /** 可控失败监听器，用于验证事件异常回滚。 */
    @Autowired private FailingDisabledListener failingListener;
    /** Dashboard 生产 MyBatis 查询。 */
    @Autowired private AiDashboardQueryMapper dashboardQueryMapper;

    /** 把 Spring 数据源指向本测试的 PostgreSQL。 */
    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
    }

    /** 每个用例重建最小用户、Token 与审计夹具。 */
    @BeforeEach
    void seedDatabase() {
        failingListener.fail(false);
        jdbc.update("DELETE FROM system_operation_audit");
        jdbc.update("DELETE FROM system_user_role");
        jdbc.update("DELETE FROM ai_mcp_access_token");
        jdbc.update("DELETE FROM \"system_user\"");
        insertUser(1L, "operator", true);
        insertUser(8L, "target", true);
        insertToken(101L, 8L, 1);
        insertToken(102L, 8L, 1);
    }

    /** 禁用用户同步禁用全部 Token，并把真实影响数写入审计。 */
    @Test
    void disableShouldCommitUserTokensAndAffectedCountAudit() {
        userService.updateStatus(1L, status(8L, false));

        assertEquals(false, enabled(8L));
        assertEquals(0, enabledTokenCount(8L));
        assertEquals(2, affectedTokenCount(8L));
    }

    /** 任一同步监听器失败时，用户状态与 Token 状态必须整体回滚。 */
    @Test
    void listenerFailureShouldRollbackUserAndTokenChanges() {
        failingListener.fail(true);

        assertThrows(IllegalStateException.class,
                () -> userService.updateStatus(1L, status(8L, false)));

        assertEquals(0, failingListener.observedEnabledTokenCount());
        assertEquals(true, enabled(8L));
        assertEquals(2, enabledTokenCount(8L));
        assertEquals(0, auditCount(8L));
    }

    /** 重新启用用户只恢复用户状态，不恢复历史 Token。 */
    @Test
    void reEnableShouldNotRestoreDisabledTokens() {
        userService.updateStatus(1L, status(8L, false));

        userService.updateStatus(1L, status(8L, true));

        assertEquals(true, enabled(8L));
        assertEquals(0, enabledTokenCount(8L));
    }

    /** 生产 Dashboard SQL 按 enabled 布尔值统计启用用户数和用户总数。 */
    @Test
    void dashboardQueryShouldCountEnabledAndTotalUsers() {
        jdbc.update("DELETE FROM ai_mcp_access_token");
        jdbc.update("DELETE FROM \"system_user\"");
        insertUser(11L, "enabled-1", true);
        insertUser(12L, "enabled-2", true);
        insertUser(13L, "enabled-3", true);
        insertUser(14L, "disabled-1", false);
        insertUser(15L, "disabled-2", false);

        UserSummaryRow summary = dashboardQueryMapper.selectUserSummary();

        assertEquals(3L, summary.getEnabled());
        assertEquals(5L, summary.getTotal());
    }

    /** 停止测试 PostgreSQL。 */
    @AfterAll
    static void closePostgres() throws IOException {
        POSTGRES.close();
    }

    /** 启动 PostgreSQL，失败时终止测试类初始化。 */
    private static EmbeddedPostgres startPostgres() {
        try {
            return EmbeddedPostgres.start();
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    /** 插入可参与用户管理事务的最小用户。 */
    private void insertUser(Long id, String username, boolean enabled) {
        jdbc.update("INSERT INTO \"system_user\" "
                        + "(id, username, normalized_username, display_name, password_hash, enabled, force_password_change) "
                        + "VALUES (?, ?, ?, ?, ?, ?, FALSE)",
                id, username, username, username, "hash", enabled);
    }

    /** 插入绑定目标用户的 MCP Token。 */
    private void insertToken(Long id, Long userId, int status) {
        jdbc.update("INSERT INTO ai_mcp_access_token "
                        + "(id, user_id, name, token_hash, project_id, status) VALUES (?, ?, ?, ?, ?, ?)",
                id, userId, "token-" + id, "hash-" + id, 1L, status);
    }

    /** 构造用户启停请求。 */
    private SystemUserUpdateStatusReqVO status(Long userId, boolean enabled) {
        SystemUserUpdateStatusReqVO req = new SystemUserUpdateStatusReqVO();
        req.setId(userId);
        req.setEnabled(enabled);
        return req;
    }

    /** 查询用户最终启用状态。 */
    private Boolean enabled(Long userId) {
        return jdbc.queryForObject("SELECT enabled FROM \"system_user\" WHERE id = ?", Boolean.class, userId);
    }

    /** 查询用户仍启用的 Token 数量。 */
    private Integer enabledTokenCount(Long userId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM ai_mcp_access_token WHERE user_id = ? AND status = 1", Integer.class, userId);
    }

    /** 从生产审计 JSON 中读取受影响 Token 数量。 */
    private Integer affectedTokenCount(Long userId) {
        return jdbc.queryForObject("SELECT CAST(change_summary::jsonb ->> 'affectedTokenCount' AS INTEGER) "
                        + "FROM system_operation_audit WHERE event_type = 'USER_STATUS_CHANGED' AND target_id = ?",
                Integer.class, userId);
    }

    /** 查询目标用户状态审计数量。 */
    private Integer auditCount(Long userId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM system_operation_audit WHERE target_id = ?",
                Integer.class, userId);
    }

    /** 最小真实事务应用，只装配该集成链路需要的生产组件。 */
    @SpringBootConfiguration
    @EnableTransactionManagement
    @MapperScan(basePackages = "com.ai.gateway.module", annotationClass = Mapper.class)
    @ImportAutoConfiguration({DataSourceAutoConfiguration.class,
            DataSourceTransactionManagerAutoConfiguration.class, TransactionAutoConfiguration.class,
            JdbcTemplateAutoConfiguration.class,
            FlywayAutoConfiguration.class, MybatisPlusAutoConfiguration.class, MybatisAutoConfiguration.class})
    @Import({SystemUserServiceImpl.class, SystemUserManagementRepository.class,
            SystemAuditServiceImpl.class, SystemAuditRepository.class, SystemAfterCommitExecutor.class,
            AiMcpAccessTokenServiceImpl.class, SystemUserDisabledEventListener.class,
            FailingDisabledListener.class})
    static class TestApplication {
        /** 密码端口不参与用户启停场景。 */
        @Bean SystemPasswordService passwordService() { return mock(SystemPasswordService.class); }
        /** 会话端口只在事务提交后接收注销调用。 */
        @Bean SystemAuthSessionManager sessionManager() { return mock(SystemAuthSessionManager.class); }
        /** 本测试目标用户没有角色，实时授权查询返回空集合。 */
        @Bean SystemAuthorizationQueryService authorizationQueryService() {
            return mock(SystemAuthorizationQueryService.class);
        }
    }

    /** 在生产 Token 监听器之后制造同步失败，验证整个数据库事务回滚。 */
    static class FailingDisabledListener {
        /** 是否在当前用例抛出异常。 */
        private final AtomicBoolean failing = new AtomicBoolean();
        /** 同一事务中观察到的启用 Token 数。 */
        private final AtomicInteger observedEnabledTokens = new AtomicInteger(-1);
        /** 使用事务绑定连接读取未提交状态。 */
        private final JdbcTemplate jdbc;

        /** 注入真实 JDBC 访问器。 */
        FailingDisabledListener(JdbcTemplate jdbc) {
            this.jdbc = jdbc;
        }

        /** 切换失败注入。 */
        void fail(boolean value) {
            failing.set(value);
            observedEnabledTokens.set(-1);
        }

        /** 返回抛错前在当前事务内观察到的启用 Token 数。 */
        int observedEnabledTokenCount() {
            return observedEnabledTokens.get();
        }

        /** 生产监听器完成后抛出受控异常。 */
        @EventListener
        @Order(Ordered.LOWEST_PRECEDENCE)
        public void onUserDisabled(SystemUserDisabledEvent event) {
            if (failing.get()) {
                Integer count = jdbc.queryForObject(
                        "SELECT COUNT(*) FROM ai_mcp_access_token WHERE user_id = ? AND status = 1",
                        Integer.class, event.userId());
                observedEnabledTokens.set(count == null ? -1 : count);
                throw new IllegalStateException("测试监听失败");
            }
        }
    }
}
