package com.ai.gateway.module.ai.mcp.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    /**
     * 运行态仅支持完整 MCP 远程协议，普通 HTTP 和 stdio 不进入代理执行链路。
     */
    @Test
    void remoteTransport_shouldAcceptStreamableHttpAndSseOnly() {
        assertTrue(AiMcpConstants.isRemoteTransport(AiMcpConstants.TRANSPORT_STREAMABLE_HTTP));
        assertTrue(AiMcpConstants.isRemoteTransport(AiMcpConstants.TRANSPORT_SSE));
        assertFalse(AiMcpConstants.isRemoteTransport(AiMcpConstants.TRANSPORT_HTTP));
        assertFalse(AiMcpConstants.isRemoteTransport(AiMcpConstants.TRANSPORT_STDIO));
    }
}
