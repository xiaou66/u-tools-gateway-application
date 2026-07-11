package com.ai.gateway.module.ai.audit.service;

import com.ai.gateway.module.ai.audit.dal.dataobject.AiMcpAuditLogDO;
import com.ai.gateway.module.ai.audit.dal.mapper.AiMcpAuditLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * MCP 审计服务实现。
 *
 * <p>审计写入失败只记录日志，不阻断 MCP 工具响应。该取舍保证只读上下文链路
 * 不会因为审计表短暂不可用而整体失败。</p>
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AiMcpAuditServiceImpl implements AiMcpAuditService {

    private static final int SUMMARY_MAX_LENGTH = 256;

    private static final int ERROR_MAX_LENGTH = 512;

    private static final int JSON_SUMMARY_MAX_LENGTH = 1024;

    private final AiMcpAuditLogMapper auditLogMapper;

    /**
     * 记录 MCP 调用审计。
     *
     * @param command 审计记录命令
     */
    @Override
    public void record(RecordCommand command) {
        try {
            auditLogMapper.insert(toDO(command));
        } catch (RuntimeException ex) {
            log.warn("MCP 审计日志写入失败，toolName={}", command.getToolName(), ex);
        }
    }

    private AiMcpAuditLogDO toDO(RecordCommand command) {
        AiMcpAuditLogDO log = new AiMcpAuditLogDO();
        log.setUserId(command.getUserId());
        log.setClientType(command.getClientType());
        log.setToolName(command.getToolName());
        log.setProjectKey(command.getProjectKey());
        log.setScenarioKey(command.getScenarioKey());
        log.setCapabilityKey(command.getCapabilityKey());
        log.setToolSource(command.getToolSource());
        log.setTokenId(command.getTokenId());
        log.setServerKey(command.getServerKey());
        log.setExternalToolName(command.getExternalToolName());
        log.setDurationMs(command.getDurationMs());
        log.setRequestSummary(truncate(command.getRequestSummary(), SUMMARY_MAX_LENGTH));
        log.setRequestSummaryJson(truncate(command.getRequestSummaryJson(), JSON_SUMMARY_MAX_LENGTH));
        log.setResponseSummaryJson(truncate(command.getResponseSummaryJson(), JSON_SUMMARY_MAX_LENGTH));
        log.setResultStatus(command.getResultStatus());
        log.setErrorMessage(truncate(command.getErrorMessage(), ERROR_MAX_LENGTH));
        return log;
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
