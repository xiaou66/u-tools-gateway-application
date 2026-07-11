package com.ai.gateway.module.ai.mcp.server.service;

import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpServerMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * MCP 工具定时同步器，按配置周期刷新启用 Server，并隔离单个外部服务故障。
 */
@Component
@EnableScheduling
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "ai-gateway.mcp.remote", name = "sync-enabled", havingValue = "true", matchIfMissing = true)
public class AiMcpToolSyncScheduler {
    private static final Logger LOGGER = LoggerFactory.getLogger(AiMcpToolSyncScheduler.class);

    private final AiMcpServerMapper serverMapper;
    private final AiMcpServerService serverService;

    /**
     * 顺序同步启用 Server；一个 Server 失败只记录摘要，不中断后续 Server。
     */
    @Scheduled(fixedDelayString = "${ai-gateway.mcp.remote.sync-interval:30m}")
    public void syncEnabledServers() {
        serverMapper.selectEnabled().forEach(server -> syncOne(server.getId()));
    }

    private void syncOne(Long serverId) {
        try {
            serverService.syncTools(serverId);
        } catch (RuntimeException ex) {
            LOGGER.warn("定时同步外部 MCP Server 失败，serverId={}", serverId);
        }
    }
}
