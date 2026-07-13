/*
 * 业务定位：固定自有 MCP Token 管理的身份边界，确保它不依赖角色但仍受用户状态约束。
 */
package com.ai.gateway.module.ai.mcp.token.controller.app;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.stp.StpUtil;
import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppMcpTokenCreateProjectOptionRespVO;
import com.ai.gateway.module.ai.mcp.token.service.AiMcpAccessTokenService;
import com.ai.gateway.module.ai.mcp.token.service.AiMcpTokenCreateOptionsQueryService;
import com.ai.gateway.starter.web.auth.SystemAuthenticationAccessPolicy;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.GetMapping;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 自有 MCP Token Controller 身份策略测试。 */
class AppAiMcpAccessTokenControllerTest {
    /** 查询自有 Token 前校验登录、用户启用和首次改密状态，不要求角色权限。 */
    @Test
    void listShouldApplyRealtimeUserAccessPolicy() {
        AiMcpAccessTokenService service = mock(AiMcpAccessTokenService.class);
        AiMcpTokenCreateOptionsQueryService optionsQueryService = mock(AiMcpTokenCreateOptionsQueryService.class);
        SystemAuthenticationAccessPolicy policy = mock(SystemAuthenticationAccessPolicy.class);
        when(service.listTokens(7L)).thenReturn(List.of());
        AppAiMcpAccessTokenController controller =
                new AppAiMcpAccessTokenController(service, optionsQueryService, policy);
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getLoginIdAsLong).thenReturn(7L);

            controller.list();

            stp.verify(StpUtil::checkLogin);
            verify(policy).checkAccess(7L, "/app/ai/mcp-tokens");
            verify(service).listTokens(7L);
        }
    }

    /** 创建选项沿用实时用户状态校验，但不要求任何角色权限。 */
    @Test
    void createOptionsShouldApplyUserPolicyWithoutRbacPermission() throws Exception {
        AiMcpAccessTokenService service = mock(AiMcpAccessTokenService.class);
        AiMcpTokenCreateOptionsQueryService optionsQueryService = mock(AiMcpTokenCreateOptionsQueryService.class);
        SystemAuthenticationAccessPolicy policy = mock(SystemAuthenticationAccessPolicy.class);
        when(optionsQueryService.listOptions()).thenReturn(List.of());
        AppAiMcpAccessTokenController controller =
                new AppAiMcpAccessTokenController(service, optionsQueryService, policy);
        Method method = AppAiMcpAccessTokenController.class.getMethod("createOptions");

        assertFalse(AnnotatedElementUtils.hasAnnotation(method, SaCheckPermission.class));
        assertEquals(List.of("/create-options"), List.of(method.getAnnotation(GetMapping.class).value()));
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getLoginIdAsLong).thenReturn(7L);

            controller.createOptions();

            stp.verify(StpUtil::checkLogin);
            verify(policy).checkAccess(7L, "/app/ai/mcp-tokens");
            verify(optionsQueryService).listOptions();
        }
    }

    /** 创建选项 VO 只允许返回自助创建 Token 所需字段，防止配置详情越权泄露。 */
    @Test
    void createOptionsResponseShouldExposeOnlySafeFields() {
        assertEquals(Set.of("id", "key", "name", "displayName", "scenarios"),
                fieldNames(AppMcpTokenCreateProjectOptionRespVO.class));
        assertEquals(Set.of("id", "key", "name"),
                fieldNames(AppMcpTokenCreateProjectOptionRespVO.ScenarioOption.class));
    }

    /** 提取声明字段名，避免 Lombok 生成方法影响响应字段白名单断言。 */
    private Set<String> fieldNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
                .map(field -> field.getName())
                .collect(java.util.stream.Collectors.toSet());
    }
}
