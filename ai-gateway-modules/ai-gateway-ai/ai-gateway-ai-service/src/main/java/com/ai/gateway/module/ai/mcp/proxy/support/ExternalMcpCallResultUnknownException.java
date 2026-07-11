package com.ai.gateway.module.ai.mcp.proxy.support;

/**
 * 外部 MCP 调用结果未知异常，表示请求已交给 SDK 后断流或超时，禁止自动重放。
 */
public class ExternalMcpCallResultUnknownException extends RuntimeException {
    /**
     * 保留原始异常链供服务端诊断，但不得把完整远程响应写入审计。
     *
     * @param cause SDK 调用异常
     */
    public ExternalMcpCallResultUnknownException(Throwable cause) {
        super("外部 MCP tools/call 结果未知", cause);
    }
}
