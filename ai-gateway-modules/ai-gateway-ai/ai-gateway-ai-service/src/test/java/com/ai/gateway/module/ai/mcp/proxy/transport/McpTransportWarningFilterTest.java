package com.ai.gateway.module.ai.mcp.proxy.transport;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.core.spi.FilterReply;
import io.modelcontextprotocol.spec.McpTransportException;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * MCP Transport 告警过滤测试，固定只忽略已确认无害的通知流 405 解析噪声。
 */
class McpTransportWarningFilterTest {
    private static final Logger LIFECYCLE_LOGGER = (Logger) LoggerFactory.getLogger(
            "io.modelcontextprotocol.client.LifecycleInitializer");

    /**
     * Context7 拒绝可选 GET 通知流时，SDK 的误导性 WARN 不应进入业务日志。
     */
    @Test
    void shouldDenyKnown405NotificationStreamWarning() {
        McpTransportWarningFilter filter = new McpTransportWarningFilter();
        Throwable failure = new McpTransportException(
                "Invalid SSE response. Status code: 405 Line: {\"jsonrpc\":\"2.0\"}");

        assertEquals(FilterReply.DENY,
                filter.decide(null, LIFECYCLE_LOGGER, Level.WARN, "Handling exception", null, failure));
    }

    /**
     * 认证、服务异常及其他解析错误必须继续输出，避免兼容处理隐藏真实故障。
     */
    @Test
    void shouldRemainNeutralForOtherTransportFailures() {
        McpTransportWarningFilter filter = new McpTransportWarningFilter();
        Throwable failure = new McpTransportException("Invalid SSE response. Status code: 500");

        assertEquals(FilterReply.NEUTRAL,
                filter.decide(null, LIFECYCLE_LOGGER, Level.WARN, "Handling exception", null, failure));
        assertEquals(FilterReply.NEUTRAL,
                filter.decide(null, LIFECYCLE_LOGGER, Level.ERROR, "Handling exception", null, failure));
    }
}
