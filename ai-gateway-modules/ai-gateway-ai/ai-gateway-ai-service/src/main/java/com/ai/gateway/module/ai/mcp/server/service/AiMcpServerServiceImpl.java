package com.ai.gateway.module.ai.mcp.server.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.common.enums.AiRiskLevelConstants;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityResourceRelDO;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityResourceRelMapper;
import com.ai.gateway.module.ai.mcp.common.AiMcpConstants;
import com.ai.gateway.module.ai.mcp.proxy.config.ExternalMcpCredentialParser;
import com.ai.gateway.module.ai.mcp.proxy.support.ExternalMcpClient;
import com.ai.gateway.module.ai.mcp.proxy.support.ExternalMcpToolDescriptor;
import com.ai.gateway.module.ai.mcp.proxy.transport.ExternalMcpSessionManager;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpServerCreateReqVO;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpServerDeleteImpactRespVO;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpServerRespVO;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpServerUpdateReqVO;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpToolRespVO;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpToolDO;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpServerMapper;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpToolMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Objects;
import java.util.HashSet;

import static com.ai.gateway.module.ai.common.enums.AiCapabilityTypeConstants.MCP_SERVER;
import static com.ai.gateway.module.ai.common.enums.AiCapabilityTypeConstants.MCP_TOOL;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 外部 MCP Server 服务实现，维护配置和工具快照同步。
 */
@Service
@RequiredArgsConstructor
public class AiMcpServerServiceImpl implements AiMcpServerService {
    private static final Set<String> ALLOWED_TRANSPORTS = Set.of(
            AiMcpConstants.TRANSPORT_HTTP,
            AiMcpConstants.TRANSPORT_SSE,
            AiMcpConstants.TRANSPORT_STREAMABLE_HTTP,
            AiMcpConstants.TRANSPORT_STDIO);

    private final AiMcpServerMapper serverMapper;
    private final AiMcpToolMapper toolMapper;
    private final ExternalMcpClient externalMcpClient;
    private final ExternalMcpCredentialParser credentialParser;
    private final ExternalMcpSessionManager sessionManager;
    private final AiMcpSyncStatusService syncStatusService;
    private final ApplicationEventPublisher eventPublisher;
    private final AiCapabilityResourceRelMapper resourceRelMapper;

    /** 创建外部 MCP Server。 */
    @Override
    public Long createServer(AdminAiMcpServerCreateReqVO req) {
        validateCreate(req);
        AiMcpServerDO server = newServer(req);
        serverMapper.insert(server);
        syncToolsQuietly(server.getId(), server.getTransport());
        return server.getId();
    }

    /** 更新外部 MCP Server，保留 key 稳定性。 */
    @Override
    public void updateServer(AdminAiMcpServerUpdateReqVO req) {
        AiMcpServerDO existing = validateServerExists(req.getId());
        validateCommon(req.getTransport(), req.getRiskLevel(), req.getEncryptedCredentialJson());
        AiMcpServerDO server = newServer(req);
        server.setId(req.getId());
        server.setKey(existing.getKey());
        server.setEncryptedCredentialJson(resolveCredential(existing, req));
        server.setConfigVersion(nextConfigVersion(existing));
        serverMapper.updateById(server);
        sessionManager.invalidate(req.getId());
        syncToolsQuietly(req.getId(), server.getTransport());
    }

    /** 更新外部 MCP Server 状态。 */
    @Override
    public void updateServerStatus(AdminAiUpdateStatusReqVO req) {
        validateStatus(req.getStatus());
        validateServerExists(req.getId());
        AiMcpServerDO server = new AiMcpServerDO();
        server.setId(req.getId());
        server.setStatus(req.getStatus());
        serverMapper.updateById(server);
        sessionManager.invalidate(req.getId());
        if (CommonStatusEnum.isEnable(req.getStatus())) {
            AiMcpServerDO current = validateServerExists(req.getId());
            syncToolsQuietly(req.getId(), current.getTransport());
        }
    }

    /** 分页查询 Server。 */
    @Override
    public PageResult<AdminAiMcpServerRespVO> pageServers(Long pageNo, Long pageSize) {
        Page<AiMcpServerDO> page = serverMapper.selectPage(new Page<>(pageNo, pageSize), null);
        return new PageResult<>(page.getRecords().stream().map(this::serverResp).toList(), page.getTotal());
    }

    /** 查询 Server 详情。 */
    @Override
    public AdminAiMcpServerRespVO getServer(Long id) {
        return serverResp(validateServerExists(id));
    }

    /** 同步外部 MCP tools/list 为本地快照。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncTools(Long serverId) {
        AiMcpServerDO server = validateServerExists(serverId);
        rejectUnsupportedTransport(server);
        try {
            syncToolSnapshots(server, externalMcpClient.listTools(server));
            markSyncSuccess(server);
        } catch (RuntimeException ex) {
            syncStatusService.markFailed(server.getId(), ex.getMessage());
            throw ex;
        }
    }

    /** 查询 Server 下工具快照。 */
    @Override
    public List<AdminAiMcpToolRespVO> listTools(Long serverId) {
        validateServerExists(serverId);
        return toolMapper.selectByServerId(serverId).stream().map(this::toolResp).toList();
    }

    /**
     * 统计物理删除将清理的快照、绑定关系与受影响 Capability。
     */
    @Override
    public AdminAiMcpServerDeleteImpactRespVO getDeleteImpact(Long serverId) {
        validateServerExists(serverId);
        List<AiMcpToolDO> tools = toolMapper.selectByServerId(serverId);
        List<AiCapabilityResourceRelDO> serverRelations = resourceRelMapper.selectByResource(MCP_SERVER, serverId);
        List<AiCapabilityResourceRelDO> toolRelations = resourceRelMapper.selectByResources(MCP_TOOL, toolIds(tools));
        Set<Long> capabilityIds = new HashSet<>();
        serverRelations.forEach(relation -> capabilityIds.add(relation.getCapabilityId()));
        toolRelations.forEach(relation -> capabilityIds.add(relation.getCapabilityId()));
        AdminAiMcpServerDeleteImpactRespVO impact = new AdminAiMcpServerDeleteImpactRespVO();
        impact.setToolCount(tools.size());
        impact.setServerRelationCount(serverRelations.size());
        impact.setToolRelationCount(toolRelations.size());
        impact.setAffectedCapabilityCount(capabilityIds.size());
        return impact;
    }

    /**
     * 物理删除 Server；数据库操作在同一事务回滚，已关闭的网络会话无需恢复。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteServer(Long serverId) {
        validateServerExists(serverId);
        List<Long> toolIds = toolIds(toolMapper.selectByServerId(serverId));
        markServerUnavailable(serverId);
        sessionManager.invalidate(serverId);
        resourceRelMapper.deleteByResourceIds(MCP_SERVER, List.of(serverId));
        resourceRelMapper.deleteByResourceIds(MCP_TOOL, toolIds);
        toolMapper.deleteByServerId(serverId);
        serverMapper.deleteById(serverId);
    }

    private void syncToolSnapshots(AiMcpServerDO server, List<ExternalMcpToolDescriptor> descriptors) {
        Map<String, AiMcpToolDO> existing = existingToolMap(server.getId());
        boolean changed = hasSnapshotChanged(server, existing, descriptors);
        LocalDateTime now = LocalDateTime.now();
        Set<String> currentNames = descriptors.stream().map(ExternalMcpToolDescriptor::name).collect(Collectors.toSet());
        descriptors.forEach(descriptor -> upsertTool(server, existing.get(descriptor.name()), descriptor, now));
        existing.values().stream()
                .filter(tool -> !currentNames.contains(tool.getName()))
                .forEach(this::markRemoved);
        if (changed) {
            eventPublisher.publishEvent(new McpToolsChangedEvent(server.getId()));
        }
    }

    private List<Long> toolIds(List<AiMcpToolDO> tools) {
        return tools.stream().map(AiMcpToolDO::getId).toList();
    }

    private void markServerUnavailable(Long serverId) {
        AiMcpServerDO unavailable = new AiMcpServerDO();
        unavailable.setId(serverId);
        unavailable.setStatus(CommonStatusEnum.DISABLE.getStatus());
        serverMapper.updateById(unavailable);
    }

    private void upsertTool(
            AiMcpServerDO server, AiMcpToolDO existing, ExternalMcpToolDescriptor descriptor, LocalDateTime now) {
        AiMcpToolDO tool = existing == null ? new AiMcpToolDO() : existing;
        fillTool(server, tool, descriptor, now);
        if (existing == null) {
            toolMapper.insert(tool);
            return;
        }
        toolMapper.updateById(tool);
    }

    private void fillTool(
            AiMcpServerDO server, AiMcpToolDO tool, ExternalMcpToolDescriptor descriptor, LocalDateTime now) {
        tool.setServerId(server.getId());
        tool.setName(descriptor.name());
        tool.setExposedName(server.getKey() + "." + descriptor.name());
        tool.setDisplayName(descriptor.displayName());
        tool.setDescription(descriptor.description());
        tool.setInputSchemaJson(descriptor.inputSchemaJson());
        tool.setRiskLevel(server.getRiskLevel());
        tool.setStatus(CommonStatusEnum.ENABLE.getStatus());
        tool.setSyncState(AiMcpConstants.SYNC_STATE_CURRENT);
        tool.setLastSyncTime(now);
    }

    private Map<String, AiMcpToolDO> existingToolMap(Long serverId) {
        Map<String, AiMcpToolDO> map = new LinkedHashMap<>();
        toolMapper.selectByServerId(serverId).forEach(tool -> map.put(tool.getName(), tool));
        return map;
    }

    private void markRemoved(AiMcpToolDO tool) {
        tool.setSyncState(AiMcpConstants.SYNC_STATE_REMOVED);
        tool.setStatus(CommonStatusEnum.DISABLE.getStatus());
        toolMapper.updateById(tool);
    }

    private void markSyncSuccess(AiMcpServerDO server) {
        server.setLastSyncTime(LocalDateTime.now());
        server.setLastSyncStatus(AiMcpConstants.SYNC_STATUS_SUCCESS);
        server.setLastSyncError(null);
        serverMapper.updateById(server);
    }

    private AiMcpServerDO newServer(AdminAiMcpServerCreateReqVO req) {
        AiMcpServerDO server = new AiMcpServerDO();
        server.setKey(req.getKey());
        server.setName(req.getName());
        server.setTransport(req.getTransport());
        server.setEndpoint(req.getEndpoint());
        server.setConfigJson(req.getConfigJson());
        server.setEncryptedCredentialJson(req.getEncryptedCredentialJson());
        server.setRiskLevel(req.getRiskLevel());
        server.setConfigVersion(1L);
        server.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return server;
    }

    private void validateCreate(AdminAiMcpServerCreateReqVO req) {
        validateCommon(req.getTransport(), req.getRiskLevel(), req.getEncryptedCredentialJson());
        serverMapper.selectByKey(req.getKey()).ifPresent(server -> {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "MCP Server 标识已存在");
        });
    }

    private void validateCommon(String transport, String riskLevel, String credentialJson) {
        if (!ALLOWED_TRANSPORTS.contains(transport)) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "MCP transport 不合法");
        }
        if (!allRiskLevels().contains(riskLevel)) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "风险等级不合法");
        }
        credentialParser.parseHeaders(credentialJson);
    }

    private void rejectUnsupportedTransport(AiMcpServerDO server) {
        if (!AiMcpConstants.TRANSPORT_STDIO.equals(server.getTransport())) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.NOT_IMPLEMENTED, "当前版本不支持 stdio MCP 同步");
    }

    private boolean hasSnapshotChanged(
            AiMcpServerDO server,
            Map<String, AiMcpToolDO> existing,
            List<ExternalMcpToolDescriptor> descriptors) {
        Set<String> remoteNames = descriptors.stream()
                .map(ExternalMcpToolDescriptor::name)
                .collect(Collectors.toSet());
        boolean descriptorChanged = descriptors.stream().anyMatch(descriptor -> toolChanged(
                server, existing.get(descriptor.name()), descriptor));
        if (descriptorChanged) {
            return true;
        }
        return existing.values().stream().anyMatch(tool ->
                AiMcpConstants.SYNC_STATE_CURRENT.equals(tool.getSyncState())
                        && !remoteNames.contains(tool.getName()));
    }

    private boolean toolChanged(
            AiMcpServerDO server, AiMcpToolDO tool, ExternalMcpToolDescriptor descriptor) {
        return tool == null
                || !Objects.equals(tool.getDisplayName(), descriptor.displayName())
                || !Objects.equals(tool.getDescription(), descriptor.description())
                || !Objects.equals(tool.getInputSchemaJson(), descriptor.inputSchemaJson())
                || !Objects.equals(tool.getRiskLevel(), server.getRiskLevel())
                || !CommonStatusEnum.isEnable(tool.getStatus())
                || !AiMcpConstants.SYNC_STATE_CURRENT.equals(tool.getSyncState());
    }

    private void syncToolsQuietly(Long serverId, String transport) {
        if (!AiMcpConstants.isRemoteTransport(transport)) {
            return;
        }
        try {
            syncTools(serverId);
        } catch (RuntimeException ignored) {
            // 配置写入必须保留，同步失败状态已由独立事务记录，管理员可稍后重试。
        }
    }

    private AiMcpServerDO validateServerExists(Long id) {
        AiMcpServerDO server = serverMapper.selectById(id);
        if (server == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "MCP Server 不存在");
        }
        return server;
    }

    private void validateStatus(Integer status) {
        if (CommonStatusEnum.isEnable(status) || CommonStatusEnum.isDisable(status)) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "MCP Server 状态不合法");
    }

    private Set<String> allRiskLevels() {
        return Set.of(AiRiskLevelConstants.LOW, AiRiskLevelConstants.MEDIUM,
                AiRiskLevelConstants.HIGH, AiRiskLevelConstants.CRITICAL);
    }

    private AdminAiMcpServerRespVO serverResp(AiMcpServerDO server) {
        AdminAiMcpServerRespVO resp = new AdminAiMcpServerRespVO();
        resp.setId(server.getId());
        resp.setKey(server.getKey());
        resp.setName(server.getName());
        resp.setTransport(server.getTransport());
        resp.setEndpoint(server.getEndpoint());
        resp.setConfigJson(server.getConfigJson());
        resp.setCredentialConfigured(StringUtils.hasText(server.getEncryptedCredentialJson()));
        resp.setRiskLevel(server.getRiskLevel());
        resp.setStatus(server.getStatus());
        resp.setLastSyncTime(server.getLastSyncTime());
        resp.setLastSyncStatus(server.getLastSyncStatus());
        resp.setLastSyncError(server.getLastSyncError());
        return resp;
    }

    private String resolveCredential(AiMcpServerDO existing, AdminAiMcpServerUpdateReqVO req) {
        if (Boolean.TRUE.equals(req.getClearCredential())) {
            return null;
        }
        return StringUtils.hasText(req.getEncryptedCredentialJson())
                ? req.getEncryptedCredentialJson()
                : existing.getEncryptedCredentialJson();
    }

    private Long nextConfigVersion(AiMcpServerDO existing) {
        return existing.getConfigVersion() == null ? 2L : existing.getConfigVersion() + 1;
    }

    private AdminAiMcpToolRespVO toolResp(AiMcpToolDO tool) {
        AdminAiMcpToolRespVO resp = new AdminAiMcpToolRespVO();
        resp.setId(tool.getId());
        resp.setServerId(tool.getServerId());
        resp.setName(tool.getName());
        resp.setExposedName(tool.getExposedName());
        resp.setDisplayName(tool.getDisplayName());
        resp.setDescription(tool.getDescription());
        resp.setInputSchemaJson(tool.getInputSchemaJson());
        resp.setRiskLevel(tool.getRiskLevel());
        resp.setStatus(tool.getStatus());
        resp.setSyncState(tool.getSyncState());
        resp.setLastSyncTime(tool.getLastSyncTime());
        return resp;
    }
}
