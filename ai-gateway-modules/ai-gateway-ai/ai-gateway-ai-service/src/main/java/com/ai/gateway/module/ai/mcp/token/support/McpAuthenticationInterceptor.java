package com.ai.gateway.module.ai.mcp.token.support;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import com.ai.gateway.module.ai.mcp.token.service.AiMcpAccessTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * MCP HTTP 入口鉴权拦截器，为 Streamable HTTP 与 SSE 请求建立独立访问上下文。
 */
@RequiredArgsConstructor
public class McpAuthenticationInterceptor implements HandlerInterceptor {
    /** MCP 标准 Session 请求头。 */
    private static final String SESSION_HEADER = "Mcp-Session-Id";

    private final McpBearerTokenResolver tokenResolver;
    private final AiMcpAccessTokenService tokenService;
    private final McpSessionAccessRegistry sessionRegistry;

    /**
     * 每次请求重新认证 Token，避免长连接持有过期权限。
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String plainToken = tokenResolver.resolve(request)
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.UNAUTHORIZED, "缺少 MCP Bearer Token"));
        McpAccessContext context = tokenService.authenticateAndResolve(plainToken, request.getRemoteAddr());
        bindSession(request, context.tokenId());
        McpAccessContextHolder.set(context);
        return true;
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
}
