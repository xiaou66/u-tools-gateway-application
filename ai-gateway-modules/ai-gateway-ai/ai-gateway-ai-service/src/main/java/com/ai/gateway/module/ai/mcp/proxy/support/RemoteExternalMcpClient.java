package com.ai.gateway.module.ai.mcp.proxy.support;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 远程外部 MCP 客户端占位实现，后续在代理调用任务中接入具体 MCP transport。
 */
@Component
public class RemoteExternalMcpClient implements ExternalMcpClient {
    /**
     * 当前任务只建立同步编排边界，真实远程协议接入在代理调用阶段补齐。
     */
    @Override
    public List<ExternalMcpToolDescriptor> listTools(AiMcpServerDO server) {
        throw exception(GlobalErrorCodeConstants.NOT_IMPLEMENTED, "远程 MCP tools/list 客户端尚未接入");
    }

    /**
     * 当前任务只建立调用边界，真实远程协议接入在代理调用阶段补齐。
     */
    @Override
    public Object callTool(AiMcpServerDO server, String toolName, Map<String, Object> arguments) {
        throw exception(GlobalErrorCodeConstants.NOT_IMPLEMENTED, "远程 MCP tools/call 客户端尚未接入");
    }
}
