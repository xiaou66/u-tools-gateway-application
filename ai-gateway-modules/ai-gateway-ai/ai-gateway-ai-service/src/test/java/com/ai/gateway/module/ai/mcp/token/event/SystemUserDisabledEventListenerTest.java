/*
 * 业务定位：固定用户禁用到 MCP Token 撤销的同步事件契约，保证审计数量来自真实更新结果。
 */
package com.ai.gateway.module.ai.mcp.token.event;

import com.ai.gateway.module.ai.mcp.token.service.AiMcpAccessTokenService;
import com.ai.gateway.module.system.api.user.event.SystemUserDisabledEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 用户禁用同步监听测试。 */
class SystemUserDisabledEventListenerTest {
    /** 监听器同步禁用全部 Token，并把受影响数量回填给系统域。 */
    @Test
    void disabledUserShouldDisableAllTokensAndReportAffectedCount() {
        AiMcpAccessTokenService tokenService = mock(AiMcpAccessTokenService.class);
        when(tokenService.disableAllByUserId(8L)).thenReturn(3L);
        SystemUserDisabledEvent event = new SystemUserDisabledEvent(8L, 1L);

        new SystemUserDisabledEventListener(tokenService).onUserDisabled(event);

        verify(tokenService).disableAllByUserId(8L);
        assertEquals(3L, event.affectedTokenCount());
    }
}
