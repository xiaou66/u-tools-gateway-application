/*
 * 业务定位：固定自有 MCP Token 管理的身份边界，确保它不依赖角色但仍受用户状态约束。
 */
package com.ai.gateway.module.ai.mcp.token.controller.app;

import cn.dev33.satoken.stp.StpUtil;
import com.ai.gateway.module.ai.mcp.token.service.AiMcpAccessTokenService;
import com.ai.gateway.starter.web.auth.SystemAuthenticationAccessPolicy;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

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
        SystemAuthenticationAccessPolicy policy = mock(SystemAuthenticationAccessPolicy.class);
        when(service.listTokens(7L)).thenReturn(List.of());
        AppAiMcpAccessTokenController controller = new AppAiMcpAccessTokenController(service, policy);
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getLoginIdAsLong).thenReturn(7L);

            controller.list();

            stp.verify(StpUtil::checkLogin);
            verify(policy).checkAccess(7L, "/app/ai/mcp-tokens");
            verify(service).listTokens(7L);
        }
    }
}
