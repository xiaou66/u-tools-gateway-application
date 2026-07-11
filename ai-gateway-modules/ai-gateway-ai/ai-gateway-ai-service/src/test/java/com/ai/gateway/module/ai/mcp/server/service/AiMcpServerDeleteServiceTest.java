package com.ai.gateway.module.ai.mcp.server.service;

import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityResourceRelDO;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityResourceRelMapper;
import com.ai.gateway.module.ai.mcp.proxy.config.ExternalMcpCredentialParser;
import com.ai.gateway.module.ai.mcp.proxy.support.ExternalMcpClient;
import com.ai.gateway.module.ai.mcp.proxy.transport.ExternalMcpSessionManager;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpServerDeleteImpactRespVO;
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

import static com.ai.gateway.module.ai.common.enums.AiCapabilityTypeConstants.MCP_SERVER;
import static com.ai.gateway.module.ai.common.enums.AiCapabilityTypeConstants.MCP_TOOL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

/**
 * MCP Server 物理删除测试，固定影响统计、级联范围与资源释放顺序。
 */
@ExtendWith(MockitoExtension.class)
class AiMcpServerDeleteServiceTest {
    @Mock private AiMcpServerMapper serverMapper;
    @Mock private AiMcpToolMapper toolMapper;
    @Mock private AiCapabilityResourceRelMapper resourceRelMapper;
    @Mock private ExternalMcpClient externalMcpClient;
    @Mock private ExternalMcpCredentialParser credentialParser;
    @Mock private ExternalMcpSessionManager sessionManager;
    @Mock private AiMcpSyncStatusService syncStatusService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @InjectMocks private AiMcpServerServiceImpl serverService;

    /**
     * 影响统计分别计算 Tool、两类绑定关系，并对受影响 Capability 去重。
     */
    @Test
    void shouldCountDeleteImpact() {
        when(serverMapper.selectById(1L)).thenReturn(server());
        when(toolMapper.selectByServerId(1L)).thenReturn(List.of(tool(10L), tool(11L)));
        when(resourceRelMapper.selectByResource(MCP_SERVER, 1L)).thenReturn(List.of(rel(100L, 1L)));
        when(resourceRelMapper.selectByResources(MCP_TOOL, List.of(10L, 11L)))
                .thenReturn(List.of(rel(100L, 10L), rel(101L, 11L)));

        AdminAiMcpServerDeleteImpactRespVO impact = serverService.getDeleteImpact(1L);

        assertEquals(2, impact.getToolCount());
        assertEquals(1, impact.getServerRelationCount());
        assertEquals(2, impact.getToolRelationCount());
        assertEquals(2, impact.getAffectedCapabilityCount());
    }

    /**
     * 删除必须先退出运行态，再释放会话并按外键方向清理关系、快照和 Server。
     */
    @Test
    void shouldDeleteRelationsSnapshotsAndServerInOrder() {
        when(serverMapper.selectById(1L)).thenReturn(server());
        when(toolMapper.selectByServerId(1L)).thenReturn(List.of(tool(10L), tool(11L)));

        serverService.deleteServer(1L);

        var order = inOrder(serverMapper, sessionManager, resourceRelMapper, toolMapper);
        order.verify(serverMapper).updateById(org.mockito.ArgumentMatchers.<AiMcpServerDO>argThat(
                value -> value.getId().equals(1L) && value.getStatus().equals(0)));
        order.verify(sessionManager).invalidate(1L);
        order.verify(resourceRelMapper).deleteByResourceIds(MCP_SERVER, List.of(1L));
        order.verify(resourceRelMapper).deleteByResourceIds(MCP_TOOL, List.of(10L, 11L));
        order.verify(toolMapper).deleteByServerId(1L);
        order.verify(serverMapper).deleteById(1L);
    }

    private AiMcpServerDO server() {
        AiMcpServerDO server = new AiMcpServerDO();
        server.setId(1L);
        return server;
    }

    private AiMcpToolDO tool(Long id) {
        AiMcpToolDO tool = new AiMcpToolDO();
        tool.setId(id);
        tool.setServerId(1L);
        return tool;
    }

    private AiCapabilityResourceRelDO rel(Long capabilityId, Long resourceId) {
        AiCapabilityResourceRelDO rel = new AiCapabilityResourceRelDO();
        rel.setCapabilityId(capabilityId);
        rel.setResourceId(resourceId);
        return rel;
    }
}
