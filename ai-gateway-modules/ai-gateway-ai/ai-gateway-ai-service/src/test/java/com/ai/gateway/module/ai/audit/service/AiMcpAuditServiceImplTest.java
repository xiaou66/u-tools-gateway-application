package com.ai.gateway.module.ai.audit.service;

import com.ai.gateway.module.ai.audit.dal.dataobject.AiMcpAuditLogDO;
import com.ai.gateway.module.ai.audit.dal.mapper.AiMcpAuditLogMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * MCP 审计服务测试，验证摘要截断和写入失败容错边界。
 */
@ExtendWith(MockitoExtension.class)
class AiMcpAuditServiceImplTest {

    /**
     * 审计日志 Mapper，用于验证写入实体内容。
     */
    @Mock
    private AiMcpAuditLogMapper auditLogMapper;

    /**
     * 被测 MCP 审计服务。
     */
    @InjectMocks
    private AiMcpAuditServiceImpl auditService;

    /**
     * 成功调用应写入 success 审计，便于追踪客户端读取了哪些项目上下文。
     */
    @Test
    void record_shouldInsertSuccessAuditLog() {
        AiMcpAuditService.RecordCommand command = new AiMcpAuditService.RecordCommand();
        command.setUserId(1L);
        command.setClientType("codex");
        command.setToolName("list_projects");
        command.setProjectKey("order-service");
        command.setResultStatus(AiMcpAuditService.STATUS_SUCCESS);

        auditService.record(command);

        ArgumentCaptor<AiMcpAuditLogDO> captor = ArgumentCaptor.forClass(AiMcpAuditLogDO.class);
        verify(auditLogMapper).insert(captor.capture());
        assertEquals(1L, captor.getValue().getUserId());
        assertEquals("codex", captor.getValue().getClientType());
        assertEquals("list_projects", captor.getValue().getToolName());
        assertEquals(AiMcpAuditService.STATUS_SUCCESS, captor.getValue().getResultStatus());
        assertNull(captor.getValue().getErrorMessage());
    }

    /**
     * 超长摘要和错误信息应截断，避免异常内容或任务描述无限写入审计表。
     */
    @Test
    void record_shouldTruncateSummaryAndErrorMessage() {
        AiMcpAuditService.RecordCommand command = new AiMcpAuditService.RecordCommand();
        command.setToolName("prepare_task_context");
        command.setRequestSummary("a".repeat(300));
        command.setResultStatus(AiMcpAuditService.STATUS_FAILED);
        command.setErrorMessage("b".repeat(600));

        auditService.record(command);

        ArgumentCaptor<AiMcpAuditLogDO> captor = ArgumentCaptor.forClass(AiMcpAuditLogDO.class);
        verify(auditLogMapper).insert(captor.capture());
        assertEquals(256, captor.getValue().getRequestSummary().length());
        assertEquals(512, captor.getValue().getErrorMessage().length());
    }

    /**
     * 审计写入失败不应影响 MCP 主流程，避免日志系统反向拖垮只读上下文读取。
     */
    @Test
    void record_shouldIgnoreInsertFailure() {
        AiMcpAuditService.RecordCommand command = new AiMcpAuditService.RecordCommand();
        command.setToolName("list_projects");
        command.setResultStatus(AiMcpAuditService.STATUS_SUCCESS);
        when(auditLogMapper.insert(org.mockito.ArgumentMatchers.any(AiMcpAuditLogDO.class)))
                .thenThrow(new RuntimeException("db down"));

        auditService.record(command);

        verify(auditLogMapper).insert(org.mockito.ArgumentMatchers.any(AiMcpAuditLogDO.class));
    }
}
