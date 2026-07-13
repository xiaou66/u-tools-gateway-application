/*
 * 业务定位：连接系统用户生命周期与 AI 机器凭据生命周期，确保禁用用户同步失去 MCP 访问权。
 */
package com.ai.gateway.module.ai.mcp.token.event;

import com.ai.gateway.module.ai.mcp.token.service.AiMcpAccessTokenService;
import com.ai.gateway.module.system.api.user.event.SystemUserDisabledEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** 用户禁用同步监听器，异常必须传播以回滚发布方事务。 */
@Component
@RequiredArgsConstructor
public class SystemUserDisabledEventListener {
    /** MCP Token 生命周期服务。 */
    private final AiMcpAccessTokenService tokenService;

    /** 同步禁用用户全部 MCP Token，并向系统审计回填真实影响数。 */
    @EventListener
    public void onUserDisabled(SystemUserDisabledEvent event) {
        event.reportAffectedTokenCount(tokenService.disableAllByUserId(event.userId()));
    }
}
