package com.ai.gateway.module.ai.mcp.proxy.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.audit.service.AiMcpAuditService;
import com.ai.gateway.module.ai.common.enums.AiRiskLevelConstants;
import com.ai.gateway.module.ai.mcp.common.AiMcpConstants;
import com.ai.gateway.module.ai.mcp.proxy.dto.GatewayMcpToolDescriptor;
import com.ai.gateway.module.ai.mcp.proxy.support.ExternalMcpClient;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpServerMapper;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Gateway MCP 工具代理服务测试，验证外部工具调用前的可见性校验和审计记录。
 */
@ExtendWith(MockitoExtension.class)
class McpGatewayToolProxyServiceTest {

    @Mock
    private McpGatewayToolRegistry registry;
    @Mock
    private AiMcpServerMapper mcpServerMapper;
    @Mock
    private ExternalMcpClient externalMcpClient;
    @Mock
    private AiMcpAuditService auditService;
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private McpGatewayToolProxyService proxyService;

    /**
     * 可见工具调用成功时应转发到外部 MCP Client，并记录外部工具成功审计。
     */
    @Test
    void callTool_shouldCallExternalClientAndRecordSuccessAudit() throws Exception {
        McpAccessContext context = new McpAccessContext(7L, 9L, "gateway", "bugfix");
        GatewayMcpToolDescriptor descriptor = descriptor();
        AiMcpServerDO server = server();
        Map<String, Object> arguments = Map.of("q", "BUG-1");
        Map<String, Object> expected = Map.of("ok", true);
        when(registry.listVisibleTools(context)).thenReturn(List.of(descriptor));
        when(mcpServerMapper.selectByKey("jira")).thenReturn(Optional.of(server));
        when(externalMcpClient.callTool(server, "search_issue", arguments)).thenReturn(expected);

        Object response = proxyService.callTool(context, "jira.search_issue", arguments);

        assertEquals(expected, response);
        ArgumentCaptor<AiMcpAuditService.RecordCommand> captor =
                ArgumentCaptor.forClass(AiMcpAuditService.RecordCommand.class);
        verify(auditService).record(captor.capture());
        assertEquals(7L, captor.getValue().getTokenId());
        assertEquals(9L, captor.getValue().getUserId());
        assertEquals(AiMcpConstants.TOOL_SOURCE_EXTERNAL_MCP, captor.getValue().getToolSource());
        assertEquals("jira", captor.getValue().getServerKey());
        assertEquals("search_issue", captor.getValue().getExternalToolName());
        assertEquals(AiMcpAuditService.STATUS_SUCCESS, captor.getValue().getResultStatus());
        var requestMetadata = objectMapper.readTree(captor.getValue().getRequestSummaryJson());
        var responseMetadata = objectMapper.readTree(captor.getValue().getResponseSummaryJson());
        assertEquals("q", requestMetadata.get("argumentKeys").get(0).textValue());
        assertEquals(13, requestMetadata.get("requestBytes").intValue());
        assertEquals(11, responseMetadata.get("responseBytes").intValue());
    }

    /**
     * 不在当前 token 可见列表内的工具必须拒绝，不得触发外部 MCP 调用。
     */
    @Test
    void callTool_shouldRejectInvisibleTool() {
        McpAccessContext context = new McpAccessContext(7L, 9L, "gateway", "bugfix");
        when(registry.listVisibleTools(context)).thenReturn(List.of(descriptor()));

        assertThrows(ServiceException.class, () -> proxyService.callTool(context, "jira.delete_issue", Map.of()));
    }

    /** 外部 MCP 明确返回 isError 时应保留业务结果并记录 FAILED。 */
    @Test
    void callTool_shouldRecordFailedAuditForExternalBusinessError() {
        McpAccessContext context = new McpAccessContext(7L, 9L, "gateway", "bugfix");
        AiMcpServerDO server = server();
        McpSchema.CallToolResult failure = McpSchema.CallToolResult.builder()
                .addTextContent("远程业务校验失败").isError(true).build();
        when(registry.listVisibleTools(context)).thenReturn(List.of(descriptor()));
        when(mcpServerMapper.selectByKey("jira")).thenReturn(Optional.of(server));
        when(externalMcpClient.callTool(server, "search_issue", Map.of())).thenReturn(failure);

        assertEquals(failure, proxyService.callTool(context, "jira.search_issue", Map.of()));

        ArgumentCaptor<AiMcpAuditService.RecordCommand> captor =
                ArgumentCaptor.forClass(AiMcpAuditService.RecordCommand.class);
        verify(auditService).record(captor.capture());
        assertEquals(AiMcpAuditService.STATUS_FAILED, captor.getValue().getResultStatus());
        assertEquals("外部 MCP 返回业务失败", captor.getValue().getErrorMessage());
    }

    private GatewayMcpToolDescriptor descriptor() {
        return new GatewayMcpToolDescriptor(
                "jira.search_issue",
                "搜索 Jira issue",
                "{}",
                5L,
                "jira",
                "search_issue",
                AiRiskLevelConstants.LOW);
    }

    private AiMcpServerDO server() {
        AiMcpServerDO server = new AiMcpServerDO();
        server.setId(5L);
        server.setKey("jira");
        server.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return server;
    }
}
