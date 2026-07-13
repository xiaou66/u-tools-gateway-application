package com.ai.gateway.migration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Flyway 运行时依赖契约测试，防止迁移脚本随应用打包却没有执行引擎。
 */
class FlywayRuntimeDependencyTest {
    /**
     * 应用必须同时包含 Flyway 核心引擎和 PostgreSQL 数据库支持模块。
     */
    @Test
    void runtimeClasspath_shouldContainFlywayCoreAndPostgreSqlSupport() {
        assertDoesNotThrow(() -> Class.forName("org.flywaydb.core.Flyway"));
        assertDoesNotThrow(() -> Class.forName("org.flywaydb.database.postgresql.PostgreSQLDatabaseType"));
    }
}
