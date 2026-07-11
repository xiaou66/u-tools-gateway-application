package com.ai.gateway.module.ai.mcp.proxy.transport;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import io.modelcontextprotocol.client.McpSyncClient;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 外部 MCP 会话管理器，按 Server 与配置版本复用已初始化的 SDK Client。
 */
@Component
@RequiredArgsConstructor
public class ExternalMcpSessionManager {
    private final ExternalMcpClientRegistry clientRegistry;
    private final Map<Long, SessionEntry> sessions = new HashMap<>();

    /**
     * 获取当前配置版本的会话；版本变化时关闭旧连接后再建立新连接。
     *
     * @param server Server 连接配置
     * @return 可复用的 SDK Client
     */
    public synchronized McpSyncClient getOrCreate(AiMcpServerDO server) {
        validateIdentity(server);
        SessionEntry current = sessions.get(server.getId());
        if (current != null && current.configVersion().equals(server.getConfigVersion())) {
            return current.client();
        }
        close(current);
        McpSyncClient client = clientRegistry.require(server.getTransport()).connect(server);
        sessions.put(server.getId(), new SessionEntry(server.getConfigVersion(), client));
        return client;
    }

    /**
     * 使指定 Server 的缓存连接失效，用于更新、禁用和删除后的资源回收。
     *
     * @param serverId Server 主键
     */
    public synchronized void invalidate(Long serverId) {
        close(sessions.remove(serverId));
    }

    /**
     * 应用停止时关闭全部远程会话，单个关闭失败不阻塞其余资源释放。
     */
    @PreDestroy
    public synchronized void closeAll() {
        sessions.values().forEach(this::close);
        sessions.clear();
    }

    private void validateIdentity(AiMcpServerDO server) {
        if (server == null || server.getId() == null || server.getConfigVersion() == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "MCP Server 缺少会话标识或配置版本");
        }
    }

    private void close(SessionEntry entry) {
        if (entry == null) {
            return;
        }
        try {
            entry.client().close();
        } catch (RuntimeException ignored) {
            // 关闭旧会话失败时仍需允许配置切换或应用继续退出。
        }
    }

    private record SessionEntry(Long configVersion, McpSyncClient client) {
    }
}
