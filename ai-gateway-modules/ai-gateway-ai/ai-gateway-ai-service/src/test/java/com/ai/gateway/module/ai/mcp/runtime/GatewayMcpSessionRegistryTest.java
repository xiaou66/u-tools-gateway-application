package com.ai.gateway.module.ai.mcp.runtime;

import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * MCP Session 注册表测试，确保失效授权上下文不会阻断其他活跃客户端通知。
 */
class GatewayMcpSessionRegistryTest {

    /** 单个失效 Session 的可见性判断异常必须被隔离并从注册表移除。 */
    @Test
    void notifyToolsChanged_shouldRemoveInvalidSessionAndContinueOthers() {
        GatewayMcpSessionRegistry registry = new GatewayMcpSessionRegistry();
        AtomicInteger activeNotifications = new AtomicInteger();
        AtomicInteger staleChecks = new AtomicInteger();
        registry.register("stale", context("deleted-project"), () -> { });
        registry.register("active", context("active-project"), activeNotifications::incrementAndGet);

        registry.notifyToolsChanged(1L, context -> {
            if ("deleted-project".equals(context.projectKey())) {
                staleChecks.incrementAndGet();
                throw new IllegalStateException("项目已删除");
            }
            return true;
        });
        registry.notifyToolsChanged(1L, context -> true);

        assertEquals(1, staleChecks.get());
        assertEquals(2, activeNotifications.get());
    }

    /** 构造最小 Session 授权上下文。 */
    private McpAccessContext context(String projectKey) {
        return new McpAccessContext(1L, 1L, projectKey, "scenario");
    }
}
