package com.ai.gateway.starter.mybatis;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.autoconfigure.ConfigurationCustomizer;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.TypeHandlerRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.annotation.ImportCandidates;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MyBatis 自动配置导入测试，确保 starter 打包后可以进入 Spring Boot 3 自动配置链路。
 */
class MybatisAutoConfigurationImportTest {
    /**
     * 自动配置候选必须暴露 MybatisAutoConfiguration，避免仅有 class 文件但未被自动装载。
     */
    @Test
    void shouldExposeAiGatewayMybatisAutoConfiguration() {
        ImportCandidates candidates = ImportCandidates.load(AutoConfiguration.class,
                MybatisAutoConfigurationImportTest.class.getClassLoader());

        assertTrue(candidates.getCandidates().contains(MybatisAutoConfiguration.class.getName()));
    }

    /**
     * 自动配置加载后必须提供 MetaObjectHandler，资源采集等依赖 BaseDO 自动填充的写入流程才不会写出空时间。
     */
    @Test
    void shouldRegisterMetaObjectHandlerBean() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(MybatisAutoConfiguration.class))
                .run(context -> assertTrue(context.getBeansOfType(MetaObjectHandler.class)
                        .containsKey("defaultMetaObjectHandler")));
    }

    /**
     * 自动配置除自动填充外，还必须注册 PostgreSQL `timestamptz` 的时间处理器，
     * 否则资源模块读取候选或批次记录时会落回 MyBatis 默认实现并在 JDBC 层报类型转换错误。
     */
    @Test
    void shouldRegisterLocalDateTimeConfigurationCustomizer() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(MybatisAutoConfiguration.class))
                .run(context -> {
                    ConfigurationCustomizer customizer = context.getBean(ConfigurationCustomizer.class);
                    MybatisConfiguration configuration = new MybatisConfiguration();
                    customizer.customize(configuration);

                    TypeHandlerRegistry registry = configuration.getTypeHandlerRegistry();
                    assertTrue(registry.getTypeHandler(LocalDateTime.class, JdbcType.TIMESTAMP)
                            instanceof com.ai.gateway.starter.mybatis.type.PostgreSqlTimestamptzLocalDateTimeTypeHandler);
                });
    }
}
