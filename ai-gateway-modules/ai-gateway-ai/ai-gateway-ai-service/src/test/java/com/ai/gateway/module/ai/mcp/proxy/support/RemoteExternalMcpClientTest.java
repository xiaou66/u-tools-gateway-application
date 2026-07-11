package com.ai.gateway.module.ai.mcp.proxy.support;

import com.ai.gateway.module.ai.mcp.proxy.transport.ExternalMcpSessionManager;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 远程 MCP 操作测试，固定只读重试和有副作用调用不重放的边界。
 */
class RemoteExternalMcpClientTest {
    private ExternalMcpSessionManager sessionManager;
    private RemoteExternalMcpClient externalClient;
    private AiMcpServerDO server;

    /**
     * 使用真实 JSON 序列化器验证 SDK Schema 到快照描述的转换结果。
     */
    @BeforeEach
    void setUp() {
        sessionManager = mock(ExternalMcpSessionManager.class);
        externalClient = new RemoteExternalMcpClient(sessionManager, new ObjectMapper());
        server = new AiMcpServerDO();
        server.setId(7L);
        server.setConfigVersion(2L);
    }

    /**
     * tools/list 属于只读操作，连接失效时允许关闭旧会话并重试一次。
     */
    @Test
    void shouldRetryListToolsOnceAfterConnectionFailure() {
        McpSyncClient failedClient = mock(McpSyncClient.class);
        McpSyncClient recoveredClient = mock(McpSyncClient.class);
        when(sessionManager.getOrCreate(server)).thenReturn(failedClient, recoveredClient);
        when(failedClient.listTools()).thenThrow(new IllegalStateException("connection closed"));
        McpSchema.JsonSchema schema = new McpSchema.JsonSchema(
                "object", Map.of("query", Map.of("type", "string")), List.of("query"), false, null, null);
        McpSchema.Tool tool = new McpSchema.Tool(
                "search", "Search", "搜索内容", schema, null, null, null);
        when(recoveredClient.listTools()).thenReturn(new McpSchema.ListToolsResult(List.of(tool), null));

        List<ExternalMcpToolDescriptor> result = externalClient.listTools(server);

        assertEquals(1, result.size());
        assertEquals("search", result.getFirst().name());
        assertEquals("Search", result.getFirst().displayName());
        assertEquals("搜索内容", result.getFirst().description());
        verify(sessionManager).invalidate(7L);
        verify(sessionManager, times(2)).getOrCreate(server);
    }

    /**
     * tools/call 可能已在外部执行，任何异常都必须原样上抛且不得自动重放。
     */
    @Test
    void shouldNeverReplayCallToolAfterFailure() {
        McpSyncClient client = mock(McpSyncClient.class);
        when(sessionManager.getOrCreate(server)).thenReturn(client);
        McpSchema.CallToolRequest request = new McpSchema.CallToolRequest("write", Map.of("value", "x"));
        when(client.callTool(request)).thenThrow(new IllegalStateException("response lost"));

        assertThrows(ExternalMcpCallResultUnknownException.class,
                () -> externalClient.callTool(server, "write", Map.of("value", "x")));

        verify(client, times(1)).callTool(request);
        verify(sessionManager, times(1)).getOrCreate(server);
    }
}
