package com.ai.gateway.module.ai.mcp.server.service;

import com.ai.gateway.module.ai.mcp.common.AiMcpConstants;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpServerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * MCP 同步失败状态服务，以独立事务保存诊断结果，避免随快照事务一起回滚。
 */
@Service
@RequiredArgsConstructor
public class AiMcpSyncStatusService {
    private static final int MAX_ERROR_LENGTH = 1000;

    private final AiMcpServerMapper serverMapper;

    /**
     * 独立提交同步失败状态；仅保存摘要，避免外部响应或凭证进入数据库。
     *
     * @param serverId Server 主键
     * @param errorMessage 异常摘要
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(Long serverId, String errorMessage) {
        AiMcpServerDO server = new AiMcpServerDO();
        server.setId(serverId);
        server.setLastSyncTime(LocalDateTime.now());
        server.setLastSyncStatus(AiMcpConstants.SYNC_STATUS_FAILED);
        server.setLastSyncError(sanitize(errorMessage));
        serverMapper.updateById(server);
    }

    private String sanitize(String errorMessage) {
        if (errorMessage == null) {
            return "外部 MCP 同步失败";
        }
        String singleLine = errorMessage.replace('\n', ' ').replace('\r', ' ');
        return singleLine.length() <= MAX_ERROR_LENGTH
                ? singleLine
                : singleLine.substring(0, MAX_ERROR_LENGTH);
    }
}
