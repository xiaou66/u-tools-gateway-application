package com.ai.gateway.module.ai.mcp.server.service;

import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpServerMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * MCP 工具定时同步测试，确保外部单点故障不会阻断其他 Server。
 */
class AiMcpToolSyncSchedulerTest {
    /**
     * Scheduler 必须按查询顺序尝试全部启用 Server，即使前一个同步失败。
     */
    @Test
    void shouldContinueAfterOneServerFails() {
        AiMcpServerMapper serverMapper = mock(AiMcpServerMapper.class);
        AiMcpServerService serverService = mock(AiMcpServerService.class);
        when(serverMapper.selectEnabled()).thenReturn(List.of(server(1L), server(2L)));
        doThrow(new IllegalStateException("offline")).when(serverService).syncTools(1L);
        AiMcpToolSyncScheduler scheduler = new AiMcpToolSyncScheduler(serverMapper, serverService);

        scheduler.syncEnabledServers();

        var order = inOrder(serverService);
        order.verify(serverService).syncTools(1L);
        order.verify(serverService).syncTools(2L);
    }

    private AiMcpServerDO server(Long id) {
        AiMcpServerDO server = new AiMcpServerDO();
        server.setId(id);
        return server;
    }
}
