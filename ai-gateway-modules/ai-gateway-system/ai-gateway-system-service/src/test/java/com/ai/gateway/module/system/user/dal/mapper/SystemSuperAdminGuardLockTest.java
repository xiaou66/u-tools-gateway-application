package com.ai.gateway.module.system.user.dal.mapper;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 超级管理员保底锁并发测试，直接执行 Mapper 声明的生产 PostgreSQL SQL。
 */
class SystemSuperAdminGuardLockTest {
    /** 测试 PostgreSQL。 */
    private static EmbeddedPostgres postgres;
    /** 测试数据源。 */
    private static DataSource dataSource;

    /** 启动真实 PostgreSQL，advisory lock 语义不使用内存数据库模拟。 */
    @BeforeAll
    static void startPostgres() throws Exception {
        postgres = EmbeddedPostgres.start();
        dataSource = postgres.getPostgresDatabase();
    }

    /** 释放真实 PostgreSQL 进程。 */
    @AfterAll
    static void stopPostgres() throws Exception {
        postgres.close();
    }

    /** 第二个事务必须等待第一个事务结束后才能获得同一稳定锁。 */
    @Test
    void acquireSuperAdminGuardLock_shouldSerializeConcurrentTransactions() throws Exception {
        String sql = productionLockSql();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try (Connection first = dataSource.getConnection(); Connection second = dataSource.getConnection()) {
            first.setAutoCommit(false);
            second.setAutoCommit(false);
            execute(first, sql);
            Future<?> blocked = executor.submit(() -> executeUnchecked(second, sql));

            assertThrows(TimeoutException.class, () -> blocked.get(Duration.ofMillis(200).toMillis(), TimeUnit.MILLISECONDS));
            first.commit();
            assertDoesNotThrow(() -> blocked.get(Duration.ofSeconds(2).toMillis(), TimeUnit.MILLISECONDS));
            second.commit();
        } finally {
            executor.shutdownNow();
        }
    }

    /** 读取 Mapper 方法的生产 SQL，避免测试复制锁键后与实现漂移。 */
    private String productionLockSql() throws Exception {
        Select select = SystemUserMapper.class.getMethod("acquireSuperAdminGuardLock").getAnnotation(Select.class);
        return String.join(" ", select.value());
    }

    /** 在指定事务连接执行锁 SQL。 */
    private void execute(Connection connection, String sql) throws Exception {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    /** 在线程任务中把 SQL 异常转换为不可忽略失败。 */
    private void executeUnchecked(Connection connection, String sql) {
        try {
            execute(connection, sql);
        } catch (Exception ex) {
            throw new IllegalStateException("获取超级管理员保底锁失败", ex);
        }
    }
}
