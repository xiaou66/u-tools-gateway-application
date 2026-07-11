package com.ai.gateway.module.ai.mcp.server.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.module.ai.mcp.common.AiMcpConstants;
import com.ai.gateway.module.ai.mcp.proxy.support.ExternalMcpClient;
import com.ai.gateway.module.ai.mcp.proxy.support.ExternalMcpToolDescriptor;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpToolDO;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpServerMapper;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpToolMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
