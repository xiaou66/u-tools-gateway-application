/*
 * 业务定位：在真实 PostgreSQL 与生产 Mapper 中验证自有 MCP Token 创建选项的数据边界。
 */
package com.ai.gateway.integration;

import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppMcpTokenCreateProjectOptionRespVO;
import com.ai.gateway.module.ai.mcp.token.service.AiMcpTokenCreateOptionsQueryService;
import com.ai.gateway.module.ai.mcp.token.service.AiMcpTokenCreateOptionsQueryServiceImpl;
import com.ai.gateway.starter.mybatis.MybatisAutoConfiguration;
import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.apache.ibatis.annotations.Mapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.JdbcTemplateAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 自有 MCP Token 创建选项真实查询集成测试。 */
@SpringBootTest(classes = McpTokenCreateOptionsQueryIntegrationTest.TestApplication.class)
class McpTokenCreateOptionsQueryIntegrationTest {
    /** 测试类独占的真实 PostgreSQL。 */
    private static final EmbeddedPostgres POSTGRES = startPostgres();
    /** 生产查询服务。 */
    @Autowired
    private AiMcpTokenCreateOptionsQueryService queryService;
    /** JDBC 只负责准备覆盖边界的数据夹具。 */
    @Autowired
    private JdbcTemplate jdbc;

    /** 把 Spring 数据源指向本测试的 PostgreSQL。 */
    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
    }

    /** 每个用例重建项目、场景及绑定关系夹具。 */
    @BeforeEach
    void seedDatabase() {
        jdbc.update("DELETE FROM ai_project_scenario_rel");
        jdbc.update("DELETE FROM ai_scenario");
        jdbc.update("DELETE FROM ai_project");
        insertProject(1L, "zeta", "同名项目", "项目 Z", 1);
        insertProject(2L, "alpha", "同名项目", "项目 A", 1);
        insertProject(3L, "disabled", "禁用项目", "禁用项目", 0);
        insertScenario(11L, "zeta-scene", "同名场景", 1);
        insertScenario(12L, "alpha-scene", "同名场景", 1);
        insertScenario(13L, "disabled-scene", "禁用场景", 0);
        insertScenario(14L, "unbound-scene", "未绑定场景", 1);
        bind(1L, 11L);
        bind(1L, 12L);
        bind(1L, 13L);
        bind(3L, 14L);
    }

    /** 查询仅返回启用项目及其已绑定启用场景，并以名称和 key 确定稳定顺序。 */
    @Test
    void listOptionsShouldFilterAndSortProjectsAndBoundScenarios() {
        List<AppMcpTokenCreateProjectOptionRespVO> options = queryService.listOptions();

        assertEquals(List.of("alpha", "zeta"), options.stream().map(
                AppMcpTokenCreateProjectOptionRespVO::getKey).toList());
        assertEquals(List.of(), options.getFirst().getScenarios());
        assertEquals(List.of("alpha-scene", "zeta-scene"), options.getLast().getScenarios().stream()
                .map(AppMcpTokenCreateProjectOptionRespVO.ScenarioOption::getKey).toList());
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

    /** 插入项目夹具。 */
    private void insertProject(Long id, String key, String name, String displayName, int status) {
        jdbc.update("INSERT INTO ai_project "
                        + "(id, key, name, display_name, status, create_time, update_time) "
                        + "VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                id, key, name, displayName, status);
    }

    /** 插入场景夹具。 */
    private void insertScenario(Long id, String key, String name, int status) {
        jdbc.update("INSERT INTO ai_scenario "
                        + "(id, key, name, priority, status, create_time, update_time) "
                        + "VALUES (?, ?, ?, 0, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                id, key, name, status);
    }

    /** 插入项目场景绑定夹具。 */
    private void bind(Long projectId, Long scenarioId) {
        jdbc.update("INSERT INTO ai_project_scenario_rel "
                        + "(project_id, scenario_id, create_time, update_time) "
                        + "VALUES (?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)", projectId, scenarioId);
    }

    /** 只装配查询链路依赖的生产组件。 */
    @SpringBootConfiguration
    @MapperScan(basePackages = "com.ai.gateway.module", annotationClass = Mapper.class)
    @ImportAutoConfiguration({DataSourceAutoConfiguration.class, JdbcTemplateAutoConfiguration.class,
            FlywayAutoConfiguration.class, MybatisPlusAutoConfiguration.class, MybatisAutoConfiguration.class})
    @Import(AiMcpTokenCreateOptionsQueryServiceImpl.class)
    static class TestApplication {
    }
}
