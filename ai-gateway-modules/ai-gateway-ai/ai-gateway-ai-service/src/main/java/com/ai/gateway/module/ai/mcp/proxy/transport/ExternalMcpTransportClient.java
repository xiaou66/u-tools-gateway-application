package com.ai.gateway.module.ai.mcp.proxy.transport;

import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import io.modelcontextprotocol.client.McpSyncClient;

/**
 * 外部 MCP Transport Client，隔离不同远程协议的建连细节。
 */
public interface ExternalMcpTransportClient {
    /**
     * 返回该实现支持的持久化 Transport 标识。
     *
     * @return Transport 标识
     */
    String transport();

    /**
     * 创建并初始化远程 MCP Client，失败时不得返回未初始化会话。
     *
     * @param server Server 连接配置
     * @return 已初始化的同步 MCP Client
     */
    McpSyncClient connect(AiMcpServerDO server);
}
