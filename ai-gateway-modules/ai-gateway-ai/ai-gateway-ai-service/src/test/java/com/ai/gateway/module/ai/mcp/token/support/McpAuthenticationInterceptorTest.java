package com.ai.gateway.module.ai.mcp.token.support;

import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import com.ai.gateway.module.ai.mcp.token.service.AiMcpAccessTokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * MCP 入站鉴权测试，保证后台登录 Token 不会进入 MCP 会话。
 */
@ExtendWith(MockitoExtension.class)
class McpAuthenticationInterceptorTest {
    /** Token 服务。 */
    @Mock
    private AiMcpAccessTokenService tokenService;

    /** 每个测试后清理线程上下文，避免测试执行线程复用造成串扰。 */
    @AfterEach
    void tearDown() {
        McpAccessContextHolder.clear();
    }

    /**
     * 仅标准 Authorization Bearer 可以解析为 MCP Token。
     */
    @Test
    void resolver_shouldAcceptBearerAndIgnoreAdminTokenHeader() {
        McpBearerTokenResolver resolver = new McpBearerTokenResolver();
        MockHttpServletRequest bearerRequest = new MockHttpServletRequest();
        bearerRequest.addHeader("Authorization", "Bearer uai_mcp_abc");
        MockHttpServletRequest adminRequest = new MockHttpServletRequest();
        adminRequest.addHeader("token", "test1");

        assertEquals("uai_mcp_abc", resolver.resolve(bearerRequest).orElseThrow());
        assertTrue(resolver.resolve(adminRequest).isEmpty());
    }

    /**
     * 同一 MCP Session 不允许在后续请求中切换 Token 身份。
     */
    @Test
    void sessionRegistry_shouldRejectTokenSwitch() {
        McpSessionAccessRegistry registry = new McpSessionAccessRegistry();

        registry.bind("session-1", 10L);

        assertEquals(10L, registry.requireTokenId("session-1"));
        assertThrows(ServiceException.class, () -> registry.bind("session-1", 20L));
    }

    /**
     * 拦截器认证成功后写入上下文，并在请求完成时无条件清理。
     */
    @Test
    void interceptor_shouldSetAndClearAccessContext() throws Exception {
        McpSessionAccessRegistry registry = new McpSessionAccessRegistry();
        McpAuthenticationInterceptor interceptor = new McpAuthenticationInterceptor(
                new McpBearerTokenResolver(), tokenService, registry);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/mcp");
        request.addHeader("Authorization", "Bearer uai_mcp_abc");
        request.addHeader("Mcp-Session-Id", "session-1");
        McpAccessContext context = new McpAccessContext(10L, 7L, "order-service", "java-bug-fix");
        when(tokenService.authenticateAndResolve("uai_mcp_abc", "127.0.0.1")).thenReturn(context);
        request.setRemoteAddr("127.0.0.1");

        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
        assertEquals(context, McpAccessContextHolder.getRequired());
        assertEquals(10L, registry.requireTokenId("session-1"));

        interceptor.afterCompletion(request, new MockHttpServletResponse(), new Object(), null);
        assertNull(McpAccessContextHolder.get());
    }

    /**
     * SSE 消息提交使用 sessionId 查询参数，也必须绑定 Token 防止会话身份切换。
     */
    @Test
    void interceptor_shouldBindSseSessionFromQueryParameter() {
        McpSessionAccessRegistry registry = new McpSessionAccessRegistry();
        McpAuthenticationInterceptor interceptor = new McpAuthenticationInterceptor(
                new McpBearerTokenResolver(), tokenService, registry);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/mcp/message");
        request.addHeader("Authorization", "Bearer uai_mcp_abc");
        request.setParameter("sessionId", "sse-session");
        McpAccessContext context = new McpAccessContext(10L, 7L, "order-service", "default");
        when(tokenService.authenticateAndResolve("uai_mcp_abc", "127.0.0.1")).thenReturn(context);
        request.setRemoteAddr("127.0.0.1");

        interceptor.preHandle(request, new MockHttpServletResponse(), new Object());

        assertEquals(10L, registry.requireTokenId("sse-session"));
    }

    /**
     * 缺少 Bearer Token 时请求必须在进入 MCP Handler 前被拒绝。
     */
    @Test
    void interceptor_shouldRejectMissingBearerToken() {
        McpAuthenticationInterceptor interceptor = new McpAuthenticationInterceptor(
                new McpBearerTokenResolver(), tokenService, new McpSessionAccessRegistry());
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/mcp");

        assertThrows(ServiceException.class,
                () -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
        assertNull(McpAccessContextHolder.get());
    }
}
