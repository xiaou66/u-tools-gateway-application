package com.ai.gateway.module.ai.mcp.proxy.support;

import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;

import java.util.List;
import java.util.Map;

/**
 * 外部 MCP 客户端接口，隔离远程 transport 细节，供同步和代理调用复用。
 */
public interface ExternalMcpClient {
    /**
     * 读取外部 MCP Server 当前暴露的工具清单。
     *
     * @param server 外部 MCP Server 配置
     * @return 工具描述列表
     */
    List<ExternalMcpToolDescriptor> listTools(AiMcpServerDO server);

    /**
     * 调用外部 MCP Tool，后续代理调用链路复用该接口。
     *
     * @param server 外部 MCP Server 配置
     * @param toolName 外部 MCP 原始工具名
     * @param arguments 工具参数
     * @return 工具结果
     */
    Object callTool(AiMcpServerDO server, String toolName, Map<String, Object> arguments);
}
