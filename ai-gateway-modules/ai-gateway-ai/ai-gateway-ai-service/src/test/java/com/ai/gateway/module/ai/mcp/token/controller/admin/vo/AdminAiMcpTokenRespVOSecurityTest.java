/*
 * 业务定位：固定全局 Token 管理响应的敏感字段边界，避免管理员查询能力扩大凭据暴露。
 */
package com.ai.gateway.module.ai.mcp.token.controller.admin.vo;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;

/** 全局 MCP Token 响应安全契约测试。 */
class AdminAiMcpTokenRespVOSecurityTest {
    /** 响应类型不得定义 Token 明文或哈希字段。 */
    @Test
    void responseShouldNotExposeCredentialMaterial() {
        Set<String> fields = Arrays.stream(AdminAiMcpTokenRespVO.class.getDeclaredFields())
                .map(java.lang.reflect.Field::getName)
                .collect(Collectors.toSet());

        assertFalse(fields.contains("plainToken"));
        assertFalse(fields.contains("tokenHash"));
    }
}
