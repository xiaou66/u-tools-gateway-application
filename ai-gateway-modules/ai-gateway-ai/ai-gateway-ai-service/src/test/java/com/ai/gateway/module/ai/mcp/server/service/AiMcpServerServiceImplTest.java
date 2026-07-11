package com.ai.gateway.module.ai.mcp.server.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.module.ai.mcp.common.AiMcpConstants;
import com.ai.gateway.module.ai.mcp.proxy.config.ExternalMcpCredentialParser;
import com.ai.gateway.module.ai.mcp.proxy.support.ExternalMcpClient;
import com.ai.gateway.module.ai.mcp.proxy.support.ExternalMcpToolDescriptor;
import com.ai.gateway.module.ai.mcp.proxy.transport.ExternalMcpSessionManager;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpServerCreateReqVO;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpToolDO;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpServerMapper;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpToolMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doAnswer;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * MCP Server 服务测试，验证外部 tools/list 同步为稳定工具快照。
 */
@ExtendWith(MockitoExtension.class)
class AiMcpServerServiceImplTest {
    /** MCP Server Mapper。 */
    @Mock
    private AiMcpServerMapper serverMapper;

    /** MCP Tool Mapper。 */
    @Mock
    private AiMcpToolMapper toolMapper;

    /** 外部 MCP 客户端。 */
    @Mock
    private ExternalMcpClient externalMcpClient;

    /** 外部凭证解析器。 */
    @Mock
    private ExternalMcpCredentialParser credentialParser;

    /** 外部会话管理器。 */
    @Mock
    private ExternalMcpSessionManager sessionManager;

    /** 独立同步状态服务。 */
    @Mock
    private AiMcpSyncStatusService syncStatusService;

    /** 工具变化事件发布器。 */
    @Mock
    private ApplicationEventPublisher eventPublisher;

    /** 被测 MCP Server 服务。 */
    @InjectMocks
    private AiMcpServerServiceImpl serverService;

    /**
     * 同步时新增远端当前工具，并把本次未出现的旧工具标记为移除。
     */
    @Test
    void syncTools_shouldUpsertCurrentToolsAndMarkMissingAsRemoved() {
        AiMcpServerDO server = server(1L, "jira", AiMcpConstants.TRANSPORT_HTTP);
        when(serverMapper.selectById(1L)).thenReturn(server);
        when(externalMcpClient.listTools(server)).thenReturn(List.of(
                new ExternalMcpToolDescriptor("search_issue", "Search Issue", "{}", "搜索工单")));
        when(toolMapper.selectByServerId(1L)).thenReturn(List.of(tool(2L, 1L, "old_tool")));

        serverService.syncTools(1L);

        verify(toolMapper).insert(argThat((AiMcpToolDO tool) -> "jira.search_issue".equals(tool.getExposedName())));
        verify(toolMapper).updateById(argThat(
                (AiMcpToolDO tool) -> AiMcpConstants.SYNC_STATE_REMOVED.equals(tool.getSyncState())));
    }

    /**
     * 远程 tools/list 失败发生在任何快照写入前，旧快照必须保持原样。
     */
    @Test
    void syncTools_shouldKeepSnapshotAndRecordFailure() {
        AiMcpServerDO server = server(1L, "jira", AiMcpConstants.TRANSPORT_STREAMABLE_HTTP);
        when(serverMapper.selectById(1L)).thenReturn(server);
        when(externalMcpClient.listTools(server)).thenThrow(new IllegalStateException("remote unavailable"));

        assertThrows(IllegalStateException.class, () -> serverService.syncTools(1L));

        verifyNoInteractions(toolMapper);
        verify(syncStatusService).markFailed(1L, "remote unavailable");
    }

    /**
     * 描述、Schema 和状态均未变化时不得发送列表变化通知，避免客户端无效刷新。
     */
    @Test
    void syncTools_shouldNotPublishEventWhenSnapshotIsUnchanged() {
        AiMcpServerDO server = server(1L, "jira", AiMcpConstants.TRANSPORT_STREAMABLE_HTTP);
        ExternalMcpToolDescriptor descriptor =
                new ExternalMcpToolDescriptor("search", "Search", "{}", "搜索");
        AiMcpToolDO existing = tool(2L, 1L, "search");
        existing.setDisplayName("Search");
        existing.setDescription("搜索");
        existing.setInputSchemaJson("{}");
        existing.setRiskLevel("low");
        when(serverMapper.selectById(1L)).thenReturn(server);
        when(externalMcpClient.listTools(server)).thenReturn(List.of(descriptor));
        when(toolMapper.selectByServerId(1L)).thenReturn(List.of(existing));

        serverService.syncTools(1L);

        verify(eventPublisher, never()).publishEvent(new McpToolsChangedEvent(1L));
    }

    /**
     * 创建远程 Server 后立即拉取工具，避免新配置在首个定时周期前不可用。
     */
    @Test
    void createServer_shouldSynchronizeRemoteToolsImmediately() {
        AdminAiMcpServerCreateReqVO req = new AdminAiMcpServerCreateReqVO();
        req.setKey("jira");
        req.setName("Jira");
        req.setTransport(AiMcpConstants.TRANSPORT_STREAMABLE_HTTP);
        req.setEndpoint("http://localhost:9000/mcp");
        req.setRiskLevel("low");
        when(serverMapper.selectByKey("jira")).thenReturn(Optional.empty());
        doAnswer(invocation -> {
            AiMcpServerDO inserted = invocation.getArgument(0);
            inserted.setId(9L);
            return 1;
        }).when(serverMapper).insert(org.mockito.ArgumentMatchers.any(AiMcpServerDO.class));
        when(serverMapper.selectById(9L)).thenAnswer(invocation -> server(
                9L, "jira", AiMcpConstants.TRANSPORT_STREAMABLE_HTTP));
        when(externalMcpClient.listTools(org.mockito.ArgumentMatchers.any(AiMcpServerDO.class)))
                .thenReturn(List.of());
        when(toolMapper.selectByServerId(9L)).thenReturn(List.of());

        Long id = serverService.createServer(req);

        org.junit.jupiter.api.Assertions.assertEquals(9L, id);
        verify(externalMcpClient).listTools(org.mockito.ArgumentMatchers.any(AiMcpServerDO.class));
    }

    private AiMcpServerDO server(Long id, String key, String transport) {
        AiMcpServerDO server = new AiMcpServerDO();
        server.setId(id);
        server.setKey(key);
        server.setTransport(transport);
        server.setRiskLevel("low");
        server.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return server;
    }

    private AiMcpToolDO tool(Long id, Long serverId, String name) {
        AiMcpToolDO tool = new AiMcpToolDO();
        tool.setId(id);
        tool.setServerId(serverId);
        tool.setName(name);
        tool.setSyncState(AiMcpConstants.SYNC_STATE_CURRENT);
        tool.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return tool;
    }
}
