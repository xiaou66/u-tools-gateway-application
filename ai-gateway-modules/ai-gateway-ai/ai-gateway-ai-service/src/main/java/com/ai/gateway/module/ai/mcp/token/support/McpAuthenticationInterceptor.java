package com.ai.gateway.module.ai.mcp.token.support;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import com.ai.gateway.module.ai.mcp.token.service.AiMcpAccessTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * MCP HTTP 入口鉴权拦截器，为 Streamable HTTP 与 SSE 请求建立独立访问上下文。
 */
@RequiredArgsConstructor
public class McpAuthenticationInterceptor implements HandlerInterceptor {
    /** MCP 标准 Session 请求头。 */
    private static final String SESSION_HEADER = "Mcp-Session-Id";

    /** MCP 服务端内部错误码，表示请求在网关鉴权阶段被拒绝。 */
    private static final int MCP_AUTHENTICATION_ERROR_CODE = -32001;

    private final McpBearerTokenResolver tokenResolver;
    private final AiMcpAccessTokenService tokenService;
    private final McpSessionAccessRegistry sessionRegistry;

    /**
     * 每次请求重新认证 Token，避免长连接持有过期权限。
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        try {
            String plainToken = tokenResolver.resolve(request)
                    .orElseThrow(() -> exception(GlobalErrorCodeConstants.UNAUTHORIZED, "缺少 MCP Bearer Token"));
            McpAccessContext context = tokenService.authenticateAndResolve(plainToken, request.getRemoteAddr());
            bindSession(request, context.tokenId());
            McpAccessContextHolder.set(context);
            return true;
        } catch (ServiceException ex) {
            writeJsonRpcError(response, ex.getMessage());
            return false;
        }
    }

    /**
     * 无论 Handler 是否成功都清理线程上下文，防止容器线程复用导致身份串扰。
     */
    @Override
    public void afterCompletion(
            HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        McpAccessContextHolder.clear();
    }

    private void bindSession(HttpServletRequest request, Long tokenId) {
        String sessionId = request.getHeader(SESSION_HEADER);
        if (!StringUtils.hasText(sessionId)) {
            sessionId = request.getParameter("sessionId");
        }
        if (StringUtils.hasText(sessionId)) {
            sessionRegistry.bind(sessionId, tokenId);
        }
    }

    /**
     * 鉴权在 MCP Router 之前执行，必须自行输出协议报文，避免全局异常处理返回后台业务包装。
     */
    private void writeJsonRpcError(HttpServletResponse response, String message) {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String errorMessage = message == null ? "MCP 鉴权失败" : message;
        String body = "{\"jsonrpc\":\"2.0\",\"error\":{\"code\":" + MCP_AUTHENTICATION_ERROR_CODE
                + ",\"message\":\"" + escapeJson(errorMessage) + "\"},\"id\":null}";
        try {
            response.getWriter().write(body);
        } catch (IOException ex) {
            throw new IllegalStateException("MCP 鉴权错误响应写入失败", ex);
        }
    }

    /**
     * 错误消息来自业务异常，进行最小 JSON 转义以保证 MCP 客户端总能解析错误报文。
     */
    private String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
}
