package com.ai.gateway.module.ai.mcp.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * MCP 常量测试，保证数据库、前端和运行态使用同一组稳定字符串。
 */
class AiMcpConstantsTest {
    /**
     * 远程 transport 字符串会进入数据库和前端筛选，修改时必须显式更新迁移和页面。
     */
    @Test
    void constants_shouldExposeStableTransportValues() {
        assertEquals("HTTP", AiMcpConstants.TRANSPORT_HTTP);
        assertEquals("SSE", AiMcpConstants.TRANSPORT_SSE);
        assertEquals("STREAMABLE_HTTP", AiMcpConstants.TRANSPORT_STREAMABLE_HTTP);
        assertEquals("STDIO", AiMcpConstants.TRANSPORT_STDIO);
    }
}
