/*
 * 业务定位：验证管理端全局认证边界，防止新增 Controller 因遗漏登录注解而匿名开放。
 */
package com.ai.gateway.starter.web.auth;

import cn.dev33.satoken.stp.StpUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 管理端认证拦截器契约测试。 */
class SystemAuthenticationInterceptorTest {
    /** 登录端点允许匿名访问，且不调用业务访问策略。 */
    @Test
    void loginShouldBeAnonymousWhitelist() {
        SystemAuthenticationAccessPolicy policy = mock(SystemAuthenticationAccessPolicy.class);
        SystemAuthenticationInterceptor interceptor = new SystemAuthenticationInterceptor(policy);

        assertTrue(interceptor.preHandle(request("/admin/system/auth/login"), null, null));
    }

    /** 其他管理端请求必须登录并执行实时用户访问策略。 */
    @Test
    void adminRequestShouldRequireLoginAndCheckPolicy() {
        SystemAuthenticationAccessPolicy policy = mock(SystemAuthenticationAccessPolicy.class);
        SystemAuthenticationInterceptor interceptor = new SystemAuthenticationInterceptor(policy);
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getLoginIdAsLong).thenReturn(7L);

            assertTrue(interceptor.preHandle(request("/admin/ai/projects/page"), null, null));

            stp.verify(StpUtil::checkLogin);
            verify(policy).checkAccess(7L, "/admin/ai/projects/page");
        }
    }

    /** 浏览器预检不执行业务动作，必须先于登录校验放行。 */
    @Test
    void optionsPreflightShouldBeAllowedWithoutLogin() {
        SystemAuthenticationAccessPolicy policy = mock(SystemAuthenticationAccessPolicy.class);
        SystemAuthenticationInterceptor interceptor = new SystemAuthenticationInterceptor(policy);
        HttpServletRequest request = request("/admin/ai/projects/page");
        when(request.getMethod()).thenReturn("OPTIONS");

        assertTrue(interceptor.preHandle(request, null, null));
    }

    /** 创建只包含路径的请求替身。 */
    private HttpServletRequest request(String path) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn(path);
        return request;
    }
}
