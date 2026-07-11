package com.ai.gateway.module.ai.mcp.runtime;

import com.ai.gateway.module.ai.mcp.server.service.McpToolsChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 工具变化事件监听器，在快照事务提交后向仍有权限的活跃 Session 定向通知。
 */
@Component
@RequiredArgsConstructor
public class GatewayToolsChangedNotifier {
    private final GatewayMcpSessionRegistry sessionRegistry;
    private final GatewayDynamicToolProvider toolProvider;

    /**
     * 事务提交后发送通知；非事务测试或维护调用也允许立即执行。
     *
     * @param event 工具变化事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onToolsChanged(McpToolsChangedEvent event) {
        sessionRegistry.notifyToolsChanged(
                event.serverId(), context -> toolProvider.canSeeServer(context, event.serverId()));
    }
}
