package com.ai.gateway.module.ai.mcp.common;

/**
 * MCP 聚合代理常量，集中约束 transport、同步状态和工具来源的持久化字符串。
 */
public interface AiMcpConstants {
    /** 普通远程 HTTP MCP transport。 */
    String TRANSPORT_HTTP = "HTTP";

    /** SSE MCP transport。 */
    String TRANSPORT_SSE = "SSE";

    /** Streamable HTTP MCP transport。 */
    String TRANSPORT_STREAMABLE_HTTP = "STREAMABLE_HTTP";

    /** stdio 仅作为私有化部署预留，第一版不进入执行链路。 */
    String TRANSPORT_STDIO = "STDIO";

    /** 工具快照与远端当前 tools/list 一致。 */
    String SYNC_STATE_CURRENT = "CURRENT";

    /** 工具在最近一次同步中已从远端消失。 */
    String SYNC_STATE_REMOVED = "REMOVED";

    /** 工具同步成功但存在 schema 或描述类诊断问题。 */
    String SYNC_STATE_WARNING = "WARNING";

    /** 最近一次同步成功。 */
    String SYNC_STATUS_SUCCESS = "SUCCESS";

    /** 最近一次同步失败。 */
    String SYNC_STATUS_FAILED = "FAILED";

    /** 内置 Gateway MCP 上下文工具。 */
    String TOOL_SOURCE_BUILTIN = "BUILTIN";

    /** 由 Gateway 代理调用的外部 MCP 工具。 */
    String TOOL_SOURCE_EXTERNAL_MCP = "EXTERNAL_MCP";

    /**
     * 判断 Transport 是否属于当前版本可执行的远程 MCP 协议。
     *
     * @param transport 持久化 Transport 值
     * @return Streamable HTTP 或 SSE 返回 true
     */
    static boolean isRemoteTransport(String transport) {
        return TRANSPORT_STREAMABLE_HTTP.equals(transport) || TRANSPORT_SSE.equals(transport);
    }
}
