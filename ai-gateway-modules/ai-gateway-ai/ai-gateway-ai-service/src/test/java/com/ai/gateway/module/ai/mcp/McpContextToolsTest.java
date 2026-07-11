package com.ai.gateway.module.ai.mcp;

import com.ai.gateway.module.ai.audit.service.AiMcpAuditService;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.ListProjectsRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextRequests.PrepareTaskContextRequest;
import com.ai.gateway.module.ai.mcp.dto.McpContextResponses.ListProjectsResponse;
import com.ai.gateway.module.ai.mcp.service.McpContextToolService;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import com.ai.gateway.module.ai.mcp.token.support.McpAccessContextHolder;
import com.ai.gateway.module.ai.task.dto.PreparedTaskContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * MCP Tool 暴露层测试，验证服务调用和审计记录边界。
 */
@ExtendWith(MockitoExtension.class)
class McpContextToolsTest {

    /**
     * MCP 只读编排服务。
     */
    @Mock
    private McpContextToolService contextToolService;

    /**
     * MCP 审计服务。
     */
    @Mock
    private AiMcpAuditService auditService;

    /**
     * 项目列表成功读取后应记录 success 审计。
     */
    @Test
    void listProjects_shouldRecordSuccessAudit() {
        ListProjectsRequest request = new ListProjectsRequest();
        request.setClientType("codex");
        ListProjectsResponse expected = new ListProjectsResponse();
        when(contextToolService.listProjects(request)).thenReturn(expected);

        ListProjectsResponse response = tools().listProjects(request);

        assertEquals(expected, response);
        ArgumentCaptor<AiMcpAuditService.RecordCommand> captor =
                ArgumentCaptor.forClass(AiMcpAuditService.RecordCommand.class);
        verify(auditService).record(captor.capture());
        assertEquals("list_projects", captor.getValue().getToolName());
        assertEquals(AiMcpAuditService.STATUS_SUCCESS, captor.getValue().getResultStatus());
    }

    /**
     * 服务异常时应记录 failed 审计并继续抛出异常给 MCP 框架。
     */
    @Test
    void listProjects_shouldRecordFailedAuditWhenServiceThrows() {
        ListProjectsRequest request = new ListProjectsRequest();
        request.setClientType("codex");
        when(contextToolService.listProjects(request)).thenThrow(new IllegalStateException("boom"));

        assertThrows(IllegalStateException.class, () -> tools().listProjects(request));

        ArgumentCaptor<AiMcpAuditService.RecordCommand> captor =
                ArgumentCaptor.forClass(AiMcpAuditService.RecordCommand.class);
        verify(auditService).record(captor.capture());
        assertEquals("list_projects", captor.getValue().getToolName());
        assertEquals(AiMcpAuditService.STATUS_FAILED, captor.getValue().getResultStatus());
        assertEquals("boom", captor.getValue().getErrorMessage());
    }

    /**
     * 任务上下文请求应原样传入编排服务，避免暴露层改写业务输入。
     */
    @Test
    void prepareTaskContext_shouldPassRequestToService() {
        PrepareTaskContextRequest request = new PrepareTaskContextRequest();
        request.setProjectKey("order-service");
        request.setTask("修复金额错误");
        request.setClientType("codex");
        PreparedTaskContext expected = new PreparedTaskContext();
        when(contextToolService.prepareTaskContext(request)).thenReturn(expected);

        PreparedTaskContext response = tools().prepareTaskContext(request);

        assertEquals(expected, response);
        verify(contextToolService).prepareTaskContext(request);
    }

    /**
     * 内置工具必须把当前 MCP Token 和工具来源写入审计，保证令牌维度可追溯。
     */
    @Test
    void listProjects_shouldRecordTokenAndBuiltinSource() {
        ListProjectsRequest request = new ListProjectsRequest();
        request.setClientType("codex");
        McpAccessContextHolder.set(new McpAccessContext(10L, 1L, "order-service", "default"));
        when(contextToolService.listProjects(request)).thenReturn(new ListProjectsResponse());

        tools().listProjects(request);

        ArgumentCaptor<AiMcpAuditService.RecordCommand> captor =
                ArgumentCaptor.forClass(AiMcpAuditService.RecordCommand.class);
        verify(auditService).record(captor.capture());
        assertEquals(10L, captor.getValue().getTokenId());
        assertEquals("BUILTIN", captor.getValue().getToolSource());
    }

    /**
     * 每个用例后清理线程上下文，避免 Token 身份泄漏到后续服务测试。
     */
    @AfterEach
    void tearDown() {
        McpAccessContextHolder.clear();
    }

    private McpContextTools tools() {
        return new TestMcpContextTools(contextToolService, auditService);
    }

    /**
     * 测试专用 MCP tools，避免单元测试依赖 Sa-Token 全局登录态。
     */
    private static class TestMcpContextTools extends McpContextTools {

        TestMcpContextTools(McpContextToolService contextToolService, AiMcpAuditService auditService) {
            super(contextToolService, auditService);
        }

        @Override
        protected Long currentUserId() {
            return 1L;
        }
    }
}
