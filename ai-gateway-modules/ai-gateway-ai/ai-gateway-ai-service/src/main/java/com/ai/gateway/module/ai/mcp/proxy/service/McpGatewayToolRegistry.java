package com.ai.gateway.module.ai.mcp.proxy.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityDO;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityResourceRelDO;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityMapper;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityResourceRelMapper;
import com.ai.gateway.module.ai.common.enums.AiCapabilityTypeConstants;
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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * Gateway MCP 聚合工具注册表。
 *
 * <p>该服务按用户 MCP Token 的项目/场景上下文计算外部 MCP 工具可见列表。
 * 它只做本地配置展开和过滤，不发起远程调用，因此可作为 tools/list 和 tools/call
 * 权限校验的共同来源。</p>
 */
@Service
@RequiredArgsConstructor
public class McpGatewayToolRegistry {

    private final AiProjectMapper projectMapper;
    private final AiScenarioMapper scenarioMapper;
    private final AiScenarioCapabilityRelMapper scenarioCapabilityRelMapper;
    private final AiCapabilityMapper capabilityMapper;
    private final AiCapabilityResourceRelMapper resourceRelMapper;
    private final AiMcpServerMapper mcpServerMapper;
    private final AiMcpToolMapper mcpToolMapper;

    /**
     * 列出当前 MCP Token 可见的外部 MCP 工具。
     *
     * @param context MCP Token 访问上下文
     * @return 去重后的工具描述列表
     */
    public List<GatewayMcpToolDescriptor> listVisibleTools(McpAccessContext context) {
        AiScenarioDO scenario = resolveScenario(context);
        List<AiCapabilityDO> capabilities = loadScenarioCapabilities(scenario.getId());
        Map<String, GatewayMcpToolDescriptor> tools = new LinkedHashMap<>();
        for (AiCapabilityDO capability : capabilities) {
            appendCapabilityTools(tools, capability.getId());
        }
        return tools.values().stream().toList();
    }

    private AiScenarioDO resolveScenario(McpAccessContext context) {
        AiProjectDO project = projectMapper.selectByKey(context.projectKey())
                .filter(item -> CommonStatusEnum.isEnable(item.getStatus()))
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.BAD_REQUEST, "项目不存在或已禁用"));
        String scenarioKey = context.scenarioKey();
        if (!StringUtils.hasText(scenarioKey)) {
            scenarioKey = project.getDefaultScenarioKey();
        }
        if (!StringUtils.hasText(scenarioKey)) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "项目未配置默认场景");
        }
        return scenarioMapper.selectByKey(scenarioKey)
                .filter(item -> CommonStatusEnum.isEnable(item.getStatus()))
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.BAD_REQUEST, "场景不存在或已禁用"));
    }

    private List<AiCapabilityDO> loadScenarioCapabilities(Long scenarioId) {
        List<AiScenarioCapabilityRelDO> rels = scenarioCapabilityRelMapper.selectByScenarioId(scenarioId);
        if (rels.isEmpty()) {
            return List.of();
        }
        List<Long> capabilityIds = rels.stream().map(AiScenarioCapabilityRelDO::getCapabilityId).toList();
        Collection<AiCapabilityDO> capabilities = capabilityMapper.selectByIds(capabilityIds);
        Map<Long, AiCapabilityDO> capabilityMap = new LinkedHashMap<>();
        capabilities.forEach(capability -> capabilityMap.put(capability.getId(), capability));
        return rels.stream()
                .map(rel -> capabilityMap.get(rel.getCapabilityId()))
                .filter(Objects::nonNull)
                .filter(capability -> CommonStatusEnum.isEnable(capability.getStatus()))
                .toList();
    }

    private void appendCapabilityTools(Map<String, GatewayMcpToolDescriptor> tools, Long capabilityId) {
        List<AiCapabilityResourceRelDO> rels = resourceRelMapper.selectByCapabilityId(capabilityId);
        appendDirectTools(tools, rels);
        appendServerTools(tools, rels);
    }

    private void appendDirectTools(Map<String, GatewayMcpToolDescriptor> tools, List<AiCapabilityResourceRelDO> rels) {
        List<Long> toolIds = rels.stream()
                .filter(rel -> AiCapabilityTypeConstants.MCP_TOOL.equals(rel.getResourceType()))
                .map(AiCapabilityResourceRelDO::getResourceId)
                .toList();
        if (toolIds.isEmpty()) {
            return;
        }
        Collection<AiMcpToolDO> mcpTools = mcpToolMapper.selectByIds(toolIds);
        appendToolsWithServers(tools, mcpTools);
    }

    private void appendServerTools(Map<String, GatewayMcpToolDescriptor> tools, List<AiCapabilityResourceRelDO> rels) {
        List<Long> serverIds = rels.stream()
                .filter(rel -> AiCapabilityTypeConstants.MCP_SERVER.equals(rel.getResourceType()))
                .map(AiCapabilityResourceRelDO::getResourceId)
                .toList();
        if (serverIds.isEmpty()) {
            return;
        }
        for (AiMcpServerDO server : enabledRemoteServers(serverIds).values()) {
            appendToolsForServer(tools, server);
        }
    }

    private void appendToolsWithServers(Map<String, GatewayMcpToolDescriptor> tools, Collection<AiMcpToolDO> mcpTools) {
        List<AiMcpToolDO> availableTools = mcpTools.stream().filter(this::isAvailableTool).toList();
        if (availableTools.isEmpty()) {
            return;
        }
        List<Long> serverIds = availableTools.stream().map(AiMcpToolDO::getServerId).distinct().toList();
        Map<Long, AiMcpServerDO> serverMap = enabledRemoteServers(serverIds);
        availableTools.forEach(tool -> appendTool(tools, serverMap.get(tool.getServerId()), tool));
    }

    private void appendToolsForServer(Map<String, GatewayMcpToolDescriptor> tools, AiMcpServerDO server) {
        mcpToolMapper.selectByServerId(server.getId()).stream()
                .filter(this::isAvailableTool)
                .forEach(tool -> appendTool(tools, server, tool));
    }

    private Map<Long, AiMcpServerDO> enabledRemoteServers(List<Long> serverIds) {
        Collection<AiMcpServerDO> servers = mcpServerMapper.selectByIds(serverIds);
        Map<Long, AiMcpServerDO> serverMap = new LinkedHashMap<>();
        servers.stream()
                .filter(this::isEnabledRemoteServer)
                .forEach(server -> serverMap.put(server.getId(), server));
        return serverMap;
    }

    private void appendTool(Map<String, GatewayMcpToolDescriptor> tools, AiMcpServerDO server, AiMcpToolDO tool) {
        if (server == null) {
            return;
        }
        tools.putIfAbsent(tool.getExposedName(), new GatewayMcpToolDescriptor(
                tool.getExposedName(),
                tool.getDescription(),
                tool.getInputSchemaJson(),
                server.getId(),
                server.getKey(),
                tool.getName(),
                tool.getRiskLevel()));
    }

    private boolean isEnabledRemoteServer(AiMcpServerDO server) {
        return CommonStatusEnum.isEnable(server.getStatus())
                && !AiMcpConstants.TRANSPORT_STDIO.equals(server.getTransport());
    }

    private boolean isAvailableTool(AiMcpToolDO tool) {
        return CommonStatusEnum.isEnable(tool.getStatus())
                && AiMcpConstants.SYNC_STATE_CURRENT.equals(tool.getSyncState());
    }
}
