package com.ai.gateway.module.ai.mcp.proxy.transport;

import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import io.modelcontextprotocol.client.McpSyncClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 外部 MCP 会话管理器测试，固定 Transport 分派、版本失效与资源释放语义。
 */
class ExternalMcpSessionManagerTest {
    private ExternalMcpTransportClient httpTransportClient;
    private ExternalMcpTransportClient sseTransportClient;
    private ExternalMcpSessionManager sessionManager;

    /**
     * 每个用例使用独立 Registry，避免缓存状态在测试之间泄漏。
     */
    @BeforeEach
    void setUp() {
        httpTransportClient = transport("STREAMABLE_HTTP");
        sseTransportClient = transport("SSE");
        sessionManager = new ExternalMcpSessionManager(
                new ExternalMcpClientRegistry(List.of(httpTransportClient, sseTransportClient)));
    }

    /**
     * 相同 Server 与配置版本必须复用已经初始化的 SDK Client。
     */
    @Test
    void shouldReuseSessionForSameServerVersion() {
        AiMcpServerDO server = server(1L, 3L, "STREAMABLE_HTTP");
        McpSyncClient client = mock(McpSyncClient.class);
        when(httpTransportClient.connect(server)).thenReturn(client);

        assertSame(client, sessionManager.getOrCreate(server));
        assertSame(client, sessionManager.getOrCreate(server));

        verify(httpTransportClient, times(1)).connect(server);
    }

    /**
     * 配置版本变化意味着 Endpoint 或凭证可能改变，旧连接必须先关闭。
     */
    @Test
    void shouldCloseOldSessionWhenConfigVersionChanges() {
        AiMcpServerDO oldServer = server(1L, 3L, "STREAMABLE_HTTP");
        AiMcpServerDO newServer = server(1L, 4L, "STREAMABLE_HTTP");
        McpSyncClient oldClient = mock(McpSyncClient.class);
        McpSyncClient newClient = mock(McpSyncClient.class);
        when(httpTransportClient.connect(oldServer)).thenReturn(oldClient);
        when(httpTransportClient.connect(newServer)).thenReturn(newClient);

        assertSame(oldClient, sessionManager.getOrCreate(oldServer));
        assertSame(newClient, sessionManager.getOrCreate(newServer));

        verify(oldClient).close();
    }

    /**
     * Registry 必须按协议选择实现，并明确拒绝运行态 STDIO。
     */
    @Test
    void shouldDispatchByTransportAndRejectStdio() {
        AiMcpServerDO sseServer = server(2L, 1L, "SSE");
        McpSyncClient sseClient = mock(McpSyncClient.class);
        when(sseTransportClient.connect(sseServer)).thenReturn(sseClient);

        assertSame(sseClient, sessionManager.getOrCreate(sseServer));
        verify(sseTransportClient).connect(sseServer);
        assertThrows(ServiceException.class,
                () -> sessionManager.getOrCreate(server(3L, 1L, "STDIO")));
    }

    /**
     * 显式失效与应用关闭都必须释放底层网络资源。
     */
    @Test
    void shouldCloseSessionsOnInvalidateAndCloseAll() {
        AiMcpServerDO firstServer = server(1L, 1L, "STREAMABLE_HTTP");
        AiMcpServerDO secondServer = server(2L, 1L, "SSE");
        McpSyncClient firstClient = mock(McpSyncClient.class);
        McpSyncClient secondClient = mock(McpSyncClient.class);
        when(httpTransportClient.connect(firstServer)).thenReturn(firstClient);
        when(sseTransportClient.connect(secondServer)).thenReturn(secondClient);
        sessionManager.getOrCreate(firstServer);
        sessionManager.getOrCreate(secondServer);

        sessionManager.invalidate(1L);
        sessionManager.closeAll();

        verify(firstClient).close();
        verify(secondClient).close();
    }

    private ExternalMcpTransportClient transport(String transport) {
        ExternalMcpTransportClient client = mock(ExternalMcpTransportClient.class);
        when(client.transport()).thenReturn(transport);
        return client;
    }

    private AiMcpServerDO server(Long id, Long configVersion, String transport) {
        AiMcpServerDO server = new AiMcpServerDO();
        server.setId(id);
        server.setConfigVersion(configVersion);
        server.setTransport(transport);
        return server;
    }
}
