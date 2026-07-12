package com.ai.gateway.module.ai.mcp.proxy.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.audit.service.AiMcpAuditService;
import com.ai.gateway.module.ai.mcp.common.AiMcpConstants;
import com.ai.gateway.module.ai.mcp.proxy.dto.GatewayMcpToolDescriptor;
import com.ai.gateway.module.ai.mcp.proxy.support.ExternalMcpClient;
import com.ai.gateway.module.ai.mcp.proxy.support.ExternalMcpCallResultUnknownException;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpServerMapper;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * Gateway MCP 外部工具代理调用服务。
 *
 * <p>该服务不自行推断授权范围，调用前必须通过 {@link McpGatewayToolRegistry}
 * 校验工具在当前 token 上下文中可见，再把请求转发给外部 MCP Client。</p>
 */
@Service
@RequiredArgsConstructor
public class McpGatewayToolProxyService {

    private final McpGatewayToolRegistry registry;
    private final AiMcpServerMapper mcpServerMapper;
    private final ExternalMcpClient externalMcpClient;
    private final AiMcpAuditService auditService;
    private final ObjectMapper objectMapper;

    /**
     * 调用 Gateway 聚合暴露的外部 MCP 工具。
     *
     * @param context MCP Token 访问上下文
     * @param exposedName Gateway 对外工具名
     * @param arguments 工具参数
     * @return 外部 MCP 调用结果
     */
    public Object callTool(McpAccessContext context, String exposedName, Map<String, Object> arguments) {
        GatewayMcpToolDescriptor tool = registry.listVisibleTools(context).stream()
                .filter(item -> item.name().equals(exposedName))
                .findFirst()
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.FORBIDDEN, "MCP Token 无权调用该工具"));
        AiMcpServerDO server = mcpServerMapper.selectByKey(tool.serverKey())
                .filter(item -> CommonStatusEnum.isEnable(item.getStatus()))
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.BAD_REQUEST, "MCP Server 不存在或已禁用"));
        long start = System.currentTimeMillis();
        try {
            Object result = externalMcpClient.callTool(server, tool.externalToolName(), arguments);
            if (isBusinessFailure(result)) {
                record(context, tool, arguments, result, AiMcpAuditService.STATUS_FAILED, start,
                        "外部 MCP 返回业务失败");
                return result;
            }
            record(context, tool, arguments, result, AiMcpAuditService.STATUS_SUCCESS, start, null);
            return result;
        } catch (ExternalMcpCallResultUnknownException ex) {
            record(context, tool, arguments, null, AiMcpAuditService.STATUS_UNKNOWN, start, ex.getMessage());
            throw ex;
        } catch (RuntimeException ex) {
            record(context, tool, arguments, null, AiMcpAuditService.STATUS_FAILED, start, ex.getMessage());
            throw ex;
        }
    }

    /** 识别 MCP 协议中已得到确定响应的业务失败。 */
    private boolean isBusinessFailure(Object result) {
        return result instanceof McpSchema.CallToolResult callResult
                && Boolean.TRUE.equals(callResult.isError());
    }

    private void record(
            McpAccessContext context,
            GatewayMcpToolDescriptor tool,
            Map<String, Object> arguments,
            Object result,
            String status,
            long start,
            String errorMessage) {
        AiMcpAuditService.RecordCommand command = new AiMcpAuditService.RecordCommand();
        command.setUserId(context.userId());
        command.setTokenId(context.tokenId());
        command.setToolSource(AiMcpConstants.TOOL_SOURCE_EXTERNAL_MCP);
        command.setToolName(tool.name());
        command.setProjectKey(context.projectKey());
        command.setScenarioKey(context.scenarioKey());
        command.setServerKey(tool.serverKey());
        command.setExternalToolName(tool.externalToolName());
        command.setDurationMs(System.currentTimeMillis() - start);
        command.setRequestSummary("tool=" + tool.name());
        command.setRequestSummaryJson(requestMetadata(arguments));
        command.setResponseSummaryJson(responseMetadata(result));
        command.setResultStatus(status);
        command.setErrorMessage(errorMessage);
        auditService.record(command);
    }

    private String requestMetadata(Map<String, Object> arguments) {
        return serializeMetadata(Map.of(
                "argumentKeys", arguments.keySet().stream().sorted().toList(),
                "requestBytes", serializedSize(arguments)));
    }

    private String responseMetadata(Object result) {
        if (result == null) {
            return null;
        }
        return serializeMetadata(Map.of(
                "responseType", result.getClass().getSimpleName(),
                "responseBytes", serializedSize(result)));
    }

    private int serializedSize(Object value) {
        try {
            return objectMapper.writeValueAsBytes(value).length;
        } catch (JsonProcessingException ex) {
            return -1;
        }
    }

    private String serializeMetadata(Map<String, Object> metadata) {
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }
}
