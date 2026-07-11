package com.ai.gateway.module.ai.mcp.proxy.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityDO;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityResourceRelDO;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityMapper;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityResourceRelMapper;
import com.ai.gateway.module.ai.common.enums.AiCapabilityTypeConstants;
import com.ai.gateway.module.ai.common.enums.AiRiskLevelConstants;
import com.ai.gateway.module.ai.mcp.common.AiMcpConstants;
import com.ai.gateway.module.ai.mcp.proxy.dto.GatewayMcpToolDescriptor;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpToolDO;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpServerMapper;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpToolMapper;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import com.ai.gateway.module.ai.project.dal.dataobject.AiProjectDO;
import com.ai.gateway.module.ai.project.dal.mapper.AiProjectMapper;
import com.ai.gateway.module.ai.relation.dal.dataobject.AiScenarioCapabilityRelDO;
import com.ai.gateway.module.ai.relation.dal.mapper.AiScenarioCapabilityRelMapper;
import com.ai.gateway.module.ai.scenario.dal.dataobject.AiScenarioDO;
import com.ai.gateway.module.ai.scenario.dal.mapper.AiScenarioMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/**
 * Gateway MCP 聚合工具注册表测试，验证 token 上下文下外部 MCP 工具的可见性边界。
 */
@ExtendWith(MockitoExtension.class)
class McpGatewayToolRegistryTest {

    @Mock
    private AiProjectMapper projectMapper;
    @Mock
    private AiScenarioMapper scenarioMapper;
    @Mock
    private AiScenarioCapabilityRelMapper scenarioCapabilityRelMapper;
    @Mock
    private AiCapabilityMapper capabilityMapper;
    @Mock
    private AiCapabilityResourceRelMapper resourceRelMapper;
    @Mock
    private AiMcpServerMapper mcpServerMapper;
    @Mock
    private AiMcpToolMapper mcpToolMapper;

    @InjectMocks
    private McpGatewayToolRegistry registry;

    /**
     * 绑定 MCP Tool 时只暴露当前 token 场景授权的工具，避免客户端枚举未授权外部工具。
     */
    @Test
    void listVisibleTools_shouldReturnOnlyToolsBoundToTokenScenario() {
        McpAccessContext context = new McpAccessContext(7L, 9L, "gateway", "bugfix");
        when(projectMapper.selectByKey("gateway")).thenReturn(Optional.of(project(1L, "gateway", "bugfix")));
        when(scenarioMapper.selectByKey("bugfix")).thenReturn(Optional.of(scenario(2L, "bugfix")));
        when(scenarioCapabilityRelMapper.selectByScenarioId(2L)).thenReturn(List.of(scenarioCapabilityRel(3L)));
        when(capabilityMapper.selectByIds(List.of(3L))).thenReturn(List.of(enabledCapability(3L)));
        when(resourceRelMapper.selectByCapabilityId(3L)).thenReturn(List.of(
                resourceRel(AiCapabilityTypeConstants.MCP_TOOL, 4L)));
        when(mcpToolMapper.selectByIds(List.of(4L))).thenReturn(List.of(
                enabledTool(4L, 5L, "search_issue", "jira.search_issue", AiMcpConstants.SYNC_STATE_CURRENT)));
        when(mcpServerMapper.selectByIds(List.of(5L))).thenReturn(List.of(
                enabledServer(5L, "jira", AiMcpConstants.TRANSPORT_HTTP)));

        List<GatewayMcpToolDescriptor> tools = registry.listVisibleTools(context);

        assertEquals(List.of("jira.search_issue"), tools.stream().map(GatewayMcpToolDescriptor::name).toList());
        assertEquals("jira", tools.get(0).serverKey());
        assertEquals("search_issue", tools.get(0).externalToolName());
    }

    /**
     * 绑定 MCP Server 时展开其当前启用工具，但必须排除 stdio server 与 removed tool。
     */
    @Test
    void listVisibleTools_shouldExpandServerBindingAndFilterUnavailableTools() {
        McpAccessContext context = new McpAccessContext(7L, 9L, "gateway", null);
        when(projectMapper.selectByKey("gateway")).thenReturn(Optional.of(project(1L, "gateway", "bugfix")));
        when(scenarioMapper.selectByKey("bugfix")).thenReturn(Optional.of(scenario(2L, "bugfix")));
        when(scenarioCapabilityRelMapper.selectByScenarioId(2L)).thenReturn(List.of(scenarioCapabilityRel(3L)));
        when(capabilityMapper.selectByIds(List.of(3L))).thenReturn(List.of(enabledCapability(3L)));
        when(resourceRelMapper.selectByCapabilityId(3L)).thenReturn(List.of(
                resourceRel(AiCapabilityTypeConstants.MCP_SERVER, 5L),
                resourceRel(AiCapabilityTypeConstants.MCP_SERVER, 6L)));
        when(mcpServerMapper.selectByIds(List.of(5L, 6L))).thenReturn(List.of(
                enabledServer(5L, "jira", AiMcpConstants.TRANSPORT_HTTP),
                enabledServer(6L, "local", AiMcpConstants.TRANSPORT_STDIO)));
        when(mcpToolMapper.selectByServerId(5L)).thenReturn(List.of(
                enabledTool(4L, 5L, "search_issue", "jira.search_issue", AiMcpConstants.SYNC_STATE_CURRENT),
                enabledTool(8L, 5L, "old_issue", "jira.old_issue", AiMcpConstants.SYNC_STATE_REMOVED)));

        List<GatewayMcpToolDescriptor> tools = registry.listVisibleTools(context);

        assertEquals(List.of("jira.search_issue"), tools.stream().map(GatewayMcpToolDescriptor::name).toList());
    }

    private AiProjectDO project(Long id, String key, String defaultScenarioKey) {
        AiProjectDO project = new AiProjectDO();
        project.setId(id);
        project.setKey(key);
        project.setDefaultScenarioKey(defaultScenarioKey);
        project.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return project;
    }

    private AiScenarioDO scenario(Long id, String key) {
        AiScenarioDO scenario = new AiScenarioDO();
        scenario.setId(id);
        scenario.setKey(key);
        scenario.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return scenario;
    }

    private AiScenarioCapabilityRelDO scenarioCapabilityRel(Long capabilityId) {
        AiScenarioCapabilityRelDO rel = new AiScenarioCapabilityRelDO();
        rel.setCapabilityId(capabilityId);
        return rel;
    }

    private AiCapabilityDO enabledCapability(Long id) {
        AiCapabilityDO capability = new AiCapabilityDO();
        capability.setId(id);
        capability.setRiskLevel(AiRiskLevelConstants.LOW);
        capability.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return capability;
    }

    private AiCapabilityResourceRelDO resourceRel(String resourceType, Long resourceId) {
        AiCapabilityResourceRelDO rel = new AiCapabilityResourceRelDO();
        rel.setResourceType(resourceType);
        rel.setResourceId(resourceId);
        return rel;
    }

    private AiMcpServerDO enabledServer(Long id, String key, String transport) {
        AiMcpServerDO server = new AiMcpServerDO();
        server.setId(id);
        server.setKey(key);
        server.setTransport(transport);
        server.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return server;
    }

    private AiMcpToolDO enabledTool(Long id, Long serverId, String name, String exposedName, String syncState) {
        AiMcpToolDO tool = new AiMcpToolDO();
        tool.setId(id);
        tool.setServerId(serverId);
        tool.setName(name);
        tool.setExposedName(exposedName);
        tool.setDescription(name + " 描述");
        tool.setInputSchemaJson("{}");
        tool.setRiskLevel(AiRiskLevelConstants.LOW);
        tool.setStatus(CommonStatusEnum.ENABLE.getStatus());
        tool.setSyncState(syncState);
        return tool;
    }
}
