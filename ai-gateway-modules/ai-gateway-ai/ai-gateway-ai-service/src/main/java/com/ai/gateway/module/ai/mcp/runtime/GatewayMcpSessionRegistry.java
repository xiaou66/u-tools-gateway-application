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
        sessions.forEach((sessionId, entry) -> notifyIfVisible(sessionId, entry, visibility));
    }

    /** 判断可见性并隔离单个失效授权上下文。 */
    private void notifyIfVisible(
            String sessionId, SessionEntry entry, Predicate<McpAccessContext> visibility) {
        try {
            if (visibility.test(entry.context())) {
                entry.notifier().run();
            }
        } catch (RuntimeException ex) {
            // 授权资源已删除或通知通道已关闭时，该 Session 已无法继续可靠通知。
            sessions.remove(sessionId, entry);
        }
    }

    private record SessionEntry(McpAccessContext context, Runnable notifier) {
    }
}
