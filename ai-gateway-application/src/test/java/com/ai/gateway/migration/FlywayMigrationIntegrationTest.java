package com.ai.gateway.migration;

import com.ai.gateway.module.system.user.dal.mapper.SystemUserMapper;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.apache.ibatis.annotations.Select;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Flyway PostgreSQL 集成测试，在真实数据库进程中验证全部迁移及身份权限预置结果。
 */
class FlywayMigrationIntegrationTest {
    /** Task 1 必须创建的六张系统身份表。 */
    private static final Set<String> IDENTITY_TABLES = Set.of(
            "system_user", "system_role", "system_permission",
            "system_user_role", "system_role_permission", "system_operation_audit");
    /** 配置管理员固定权限，测试使用完整字面集合防止通配前缀替代具体关系。 */
    private static final Set<String> CONFIG_ADMIN_PERMISSIONS = Set.of(
            "ai:dashboard:read", "ai:context:prepare",
            "ai:project:read", "ai:project:create", "ai:project:update",
            "ai:project:update-status", "ai:project:assign-scenario",
            "ai:scenario:read", "ai:scenario:create", "ai:scenario:update",
            "ai:scenario:update-status", "ai:scenario:assign-capability",
            "ai:skill:read", "ai:skill:import", "ai:skill:edit", "ai:skill:check-update",
            "ai:skill:apply-update", "ai:skill:publish", "ai:skill:rollback",
            "ai:capability:read", "ai:capability:create", "ai:capability:update",
            "ai:capability:update-status", "ai:capability:assign-resource",
            "ai:mcp-server:read", "ai:mcp-server:create", "ai:mcp-server:update",
            "ai:mcp-server:update-status", "ai:mcp-server:sync", "ai:mcp-server:delete");
    /** 审计员固定只读权限。 */
    private static final Set<String> AUDITOR_PERMISSIONS = Set.of(
            "ai:dashboard:read", "ai:audit:read", "system:audit:read", "system:user:read-options");

    /** 测试进程内的真实 PostgreSQL 实例。 */
    private static EmbeddedPostgres postgres;
    /** Flyway 与 JDBC 断言共享的数据源。 */
    private static DataSource dataSource;
    /** 本次实际执行的迁移数量。 */
    private static int migrationsExecuted;

    /**
     * 启动 PostgreSQL 并通过生产类路径位置执行全部 Flyway 迁移。
     *
     * @throws Exception 数据库启动或迁移失败
     */
    @BeforeAll
    static void migrateDatabase() throws Exception {
        postgres = EmbeddedPostgres.start();
        dataSource = postgres.getPostgresDatabase();
        MigrateResult result = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load()
                .migrate();
        migrationsExecuted = result.migrationsExecuted;
    }

    /**
     * 停止嵌入式数据库并删除临时数据目录。
     *
     * @throws Exception 数据库关闭失败
     */
    @AfterAll
    static void closeDatabase() throws Exception {
        if (postgres != null) {
            postgres.close();
        }
    }

    /**
     * 全部迁移必须成功，并产生精确的身份表、权限目录、内置角色及具体角色权限关系。
     *
     * @throws SQLException 查询迁移结果失败
     */
    @Test
    void migrations_shouldCreateFixedIdentityAndRolePermissionCatalog() throws SQLException {
        assertEquals(8, migrationsExecuted);
        assertEquals(IDENTITY_TABLES, queryStrings(
                "SELECT table_name FROM information_schema.tables "
                        + "WHERE table_schema = 'public' AND table_name IN "
                        + "('system_user', 'system_role', 'system_permission', "
                        + "'system_user_role', 'system_role_permission', 'system_operation_audit')"));
        assertEquals(48, queryCount("SELECT COUNT(*) FROM system_permission"));
        assertEquals(1, queryCount(
                "SELECT COUNT(*) FROM system_permission WHERE code = 'system:user:read-options' "
                        + "AND domain = 'system' AND resource = 'user' AND action = 'read-options'"));
        assertEquals(Set.of("super_admin", "config_admin", "auditor"),
                queryStrings("SELECT code FROM system_role"));
        assertEquals(CONFIG_ADMIN_PERMISSIONS, permissionsOf("config_admin"));
        assertEquals(AUDITOR_PERMISSIONS, permissionsOf("auditor"));
        assertEquals(Set.of(), permissionsOf("super_admin"));
        assertEquals(0, queryCount("SELECT COUNT(*) FROM system_permission WHERE code LIKE '%*%'"));
    }

    /**
     * 引导锁必须阻止并发事务进入，并在持锁事务结束后由 PostgreSQL 自动释放。
     *
     * @throws Exception 读取 Mapper 契约或执行数据库事务失败
     */
    @Test
    void bootstrapLock_shouldBeExclusiveUntilTransactionEnds() throws Exception {
        String lockSql = SystemUserMapper.class.getMethod("acquireBootstrapLock")
                .getAnnotation(Select.class).value()[0];
        try (Connection first = dataSource.getConnection();
                Connection second = dataSource.getConnection()) {
            first.setAutoCommit(false);
            second.setAutoCommit(false);
            execute(first, lockSql);
            execute(second, "SET LOCAL lock_timeout = '100ms'");

            assertThrows(SQLException.class, () -> execute(second, lockSql));
            second.rollback();
            first.commit();
            assertDoesNotThrow(() -> execute(second, lockSql));
            second.rollback();
        }
    }

    /**
     * 查询指定角色绑定的具体权限码。
     */
    private Set<String> permissionsOf(String roleCode) throws SQLException {
        String sql = "SELECT permission.code FROM system_role role "
                + "JOIN system_role_permission relation ON relation.role_id = role.id "
                + "JOIN system_permission permission ON permission.id = relation.permission_id "
                + "WHERE role.code = ?";
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, roleCode);
            return readStrings(statement);
        }
    }

    /**
     * 查询单个计数结果。
     */
    private int queryCount(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            return resultSet.getInt(1);
        }
    }

    /**
     * 查询单列字符串集合。
     */
    private Set<String> queryStrings(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            return readStrings(statement);
        }
    }

    /**
     * 读取已绑定参数的单列查询结果。
     */
    private Set<String> readStrings(PreparedStatement statement) throws SQLException {
        Set<String> values = new HashSet<>();
        try (ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                values.add(resultSet.getString(1));
            }
        }
        return values;
    }

    /**
     * 执行不返回业务结果的数据库语句。
     */
    private void execute(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.execute();
        }
    }
}
