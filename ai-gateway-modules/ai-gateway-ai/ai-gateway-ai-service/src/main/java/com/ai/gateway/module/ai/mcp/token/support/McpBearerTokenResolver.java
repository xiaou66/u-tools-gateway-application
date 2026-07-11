package com.ai.gateway.module.ai.mcp.token.support;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.util.StringUtils;

import java.util.Optional;

/**
 * MCP Bearer Token 解析器，只读取标准 Authorization 请求头。
 *
 * <p>后台 Sa-Token 使用自定义 token Header，两者必须在协议入口处隔离，避免开发
 * 登录凭证被误当作具有项目、场景边界的 MCP Access Token。</p>
 */
public class McpBearerTokenResolver {
    /** 标准认证请求头。 */
    private static final String AUTHORIZATION_HEADER = "Authorization";

    /** Bearer 认证方案前缀。 */
    private static final String BEARER_PREFIX = "Bearer ";

    /**
     * 从请求中解析 Bearer Token。
     *
     * @param request 当前 HTTP 请求
     * @return 非空 Token；缺失或格式不正确时为空
     */
    public Optional<String> resolve(HttpServletRequest request) {
        String authorization = request.getHeader(AUTHORIZATION_HEADER);
        if (!StringUtils.hasText(authorization)
                || !authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            return Optional.empty();
        }
        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        return StringUtils.hasText(token) ? Optional.of(token) : Optional.empty();
    }
}
