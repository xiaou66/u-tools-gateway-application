package com.ai.gateway.module.ai.mcp.runtime;

import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Gateway MCP 活跃 Session 注册表，保存最小授权上下文与列表变化通知回调。
 */
@Component
public class GatewayMcpSessionRegistry {
    private final Map<String, SessionEntry> sessions = new ConcurrentHashMap<>();

    /**
     * 注册或刷新活跃 Session；同一 Session 的 Token 切换由鉴权层提前拒绝。
     *
     * @param sessionId MCP Session 标识
     * @param context MCP Token 访问上下文
     * @param notifier SDK tools/list_changed 通知回调
     */
    public void register(String sessionId, McpAccessContext context, Runnable notifier) {
        sessions.put(sessionId, new SessionEntry(context, notifier));
    }

    /**
     * Session 关闭后删除运行态引用，避免长期持有通知回调。
     *
     * @param sessionId MCP Session 标识
     */
    public void remove(String sessionId) {
        sessions.remove(sessionId);
    }

    /**
     * 仅通知权限谓词命中的 Session；单个通知失败不得影响快照事务或其他客户端。
     *
     * @param serverId 变化的 Server 主键
     * @param visibility 当前上下文可见性判断
     */
    public void notifyToolsChanged(Long serverId, Predicate<McpAccessContext> visibility) {
        sessions.values().stream()
                .filter(entry -> visibility.test(entry.context()))
                .forEach(this::notifySafely);
    }

    private void notifySafely(SessionEntry entry) {
        try {
            entry.notifier().run();
        } catch (RuntimeException ignored) {
            // 通知失败不改变已经提交的工具快照，客户端可在下一次 list 时自行收敛。
        }
    }

    private record SessionEntry(McpAccessContext context, Runnable notifier) {
    }
}
