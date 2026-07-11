package com.ai.gateway.module.ai.mcp.common;

import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpServerMapper;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpToolMapper;
import com.ai.gateway.module.ai.mcp.token.dal.mapper.AiMcpAccessTokenMapper;
import org.apache.ibatis.annotations.Mapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MCP Mapper 注册契约测试，防止新增数据访问接口缺少 MyBatis 注册注解导致应用启动失败。
 */
class McpMapperRegistrationTest {
    /**
     * MCP 聚合能力在控制器和运行态服务启动时会注入这些 Mapper，缺少注解会让 Spring 容器无法创建依赖链。
     */
    @Test
    void mcpMappers_shouldBeRegisteredByMyBatis() {
        assertMapper(AiMcpServerMapper.class);
        assertMapper(AiMcpToolMapper.class);
        assertMapper(AiMcpAccessTokenMapper.class);
    }

    /**
     * 使用反射验证注解契约，避免为了一个注册问题启动完整应用上下文。
     *
     * @param mapperType Mapper 接口类型
     */
    private void assertMapper(Class<?> mapperType) {
        assertTrue(mapperType.isAnnotationPresent(Mapper.class),
                () -> mapperType.getSimpleName() + " must declare @Mapper");
    }
}
