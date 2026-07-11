package com.ai.gateway.module.ai.mcp.token.support;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * MCP 访问上下文持有器。
 *
 * <p>Spring AI MCP 工具调用会跨过普通 Web 登录态，因此网关入口在完成 MCP Token
 * 鉴权后通过 ThreadLocal 传递授权边界。调用方必须在请求结束时调用 {@link #clear()}，
 * 防止线程复用导致后续请求继承上一次授权。</p>
 */
public final class McpAccessContextHolder {

    private static final ThreadLocal<McpAccessContext> CONTEXT = new ThreadLocal<>();

    private McpAccessContextHolder() {
    }

    /**
     * 写入当前 MCP 请求的访问上下文。
     *
     * @param context 已通过 token 鉴权的访问上下文
     */
    public static void set(McpAccessContext context) {
        CONTEXT.set(context);
    }

    /**
     * 读取当前 MCP 请求的访问上下文。
     *
     * @return 当前上下文；非 MCP 入口或测试未设置时返回 {@code null}
     */
    public static McpAccessContext get() {
        return CONTEXT.get();
    }

    /**
     * 读取必须存在的 MCP 访问上下文。
     *
     * @return 当前上下文
     */
    public static McpAccessContext getRequired() {
        McpAccessContext context = CONTEXT.get();
        if (context == null) {
            throw exception(GlobalErrorCodeConstants.UNAUTHORIZED, "MCP Token 未认证");
        }
        return context;
    }

    /**
     * 清理当前线程上的 MCP 访问上下文。
     */
    public static void clear() {
        CONTEXT.remove();
    }
}
