/*
 * 业务定位：在真实 Spring MVC 上下文中验证管理端认证、状态与权限拦截器的装配顺序和响应契约。
 */
package com.ai.gateway.starter.web;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.filter.SaTokenContextFilterForJakartaServlet;
import cn.dev33.satoken.spring.SaBeanInject;
import cn.dev33.satoken.spring.SaBeanRegister;
import cn.dev33.satoken.spring.SaTokenContextRegister;
import cn.dev33.satoken.stp.StpInterface;
import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.starter.web.auth.DevTestSaTokenAutoLoginInterceptor;
import com.ai.gateway.starter.web.auth.SystemAuthenticationAccessPolicy;
import com.ai.gateway.starter.web.auth.SystemAuthenticationInterceptor;
import com.ai.gateway.starter.web.test.controller.admin.TestSecurityController;
import com.ai.gateway.starter.web.test.controller.mcp.TestMcpController;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.handler.MappedInterceptor;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web Starter 安全链真实装配测试。 */
class WebSecurityMvcIntegrationTest {
    /** 验证拦截器实际注册顺序以及管理端、权限和 MCP 路由的完整行为。 */
    @Test
    void mvcShouldApplyAuthenticationChainInDeclaredOrder() {
        contextRunner().run(context -> {
            RequestMappingHandlerMapping mapping = context.getBean(RequestMappingHandlerMapping.class);
            List<? extends Class<?>> interceptorTypes = List.of(mapping.getAdaptedInterceptors()).stream()
                    .map(this::interceptorType)
                    .toList();
            assertOrdered(interceptorTypes, List.of(DevTestSaTokenAutoLoginInterceptor.class,
                    SystemAuthenticationInterceptor.class, SaInterceptor.class));

            MockMvc mvc = MockMvcBuilders.webAppContextSetup(
                            (WebApplicationContext) context.getSourceApplicationContext())
                    .addFilters(context.getBean(SaTokenContextFilterForJakartaServlet.class))
                    .build();
            assertSuccess(mvc, post("/admin/system/auth/login"));
            assertCode(mvc, get("/admin/system/auth/plain"), 401);
            assertCode(mvc, get("/admin/system/auth/plain").header("token", "test9"), 403);
            assertCode(mvc, get("/admin/system/auth/permission").header("token", "test7"), 403);
            assertSuccess(mvc, get("/admin/system/auth/permission").header("token", "test8"));
            assertSuccess(mvc, get("/mcp"));
        });
    }

    /** 构建包含真实 Web 自动配置、访问策略和权限数据源的上下文。 */
    private WebApplicationContextRunner contextRunner() {
        return new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(WebMvcAutoConfiguration.class,
                        SaTokenContextRegister.class, SaBeanRegister.class, SaBeanInject.class,
                        WebAutoConfiguration.class))
                .withPropertyValues("spring.profiles.active=test", "sa-token.token-name=token",
                        "ai-gateway.web.dev-test-token.enabled=true")
                .withBean(TestSecurityController.class)
                .withBean(TestMcpController.class)
                .withBean(SystemAuthenticationAccessPolicy.class, () -> (userId, path) -> {
                    if (userId == 9L) {
                        throw new ServiceException(403, "首次登录必须先修改密码");
                    }
                })
                .withBean(StpInterface.class, WebSecurityMvcIntegrationTest::authorizationSource);
    }

    /** 用户 8 拥有测试权限，其他用户保持空权限集合。 */
    private static StpInterface authorizationSource() {
        return new StpInterface() {
            /** 返回测试用户的实时权限。 */
            @Override
            public List<String> getPermissionList(Object loginId, String loginType) {
                return "8".equals(loginId.toString()) ? List.of("test:read") : List.of();
            }

            /** 测试不使用角色授权。 */
            @Override
            public List<String> getRoleList(Object loginId, String loginType) {
                return List.of();
            }
        };
    }

    /** 断言安全拦截器均已注册并按期望列表顺序排列。 */
    private void assertOrdered(List<? extends Class<?>> types, List<Class<?>> expectedOrder) {
        List<Integer> actualIndexes = expectedOrder.stream().map(types::indexOf).toList();
        assertTrue(actualIndexes.stream().allMatch(index -> index >= 0), types.toString());
        assertTrue(actualIndexes.equals(actualIndexes.stream().sorted().toList()), types.toString());
    }

    /** 还原路径匹配包装器中的实际业务拦截器类型。 */
    private Class<?> interceptorType(HandlerInterceptor interceptor) {
        return interceptor instanceof MappedInterceptor mapped
                ? mapped.getInterceptor().getClass()
                : interceptor.getClass();
    }

    /** 断言请求保持 HTTP 200 且业务响应成功。 */
    private void assertSuccess(MockMvc mvc, org.springframework.test.web.servlet.RequestBuilder request) throws Exception {
        mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
    }

    /** 断言请求保持 HTTP 200 且返回指定业务错误码。 */
    private void assertCode(MockMvc mvc, org.springframework.test.web.servlet.RequestBuilder request,
                            int code) throws Exception {
        mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(code));
    }
}
