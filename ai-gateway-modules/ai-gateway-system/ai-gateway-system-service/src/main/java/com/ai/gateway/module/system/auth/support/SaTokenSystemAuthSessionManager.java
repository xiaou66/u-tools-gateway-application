package com.ai.gateway.module.system.auth.support;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import org.springframework.stereotype.Component;

/**
 * Sa-Token 控制台会话适配器，使用用户主键作为唯一登录标识。
 */
@Component
public class SaTokenSystemAuthSessionManager implements SystemAuthSessionManager {
    /**
     * 每次登录生成独立 Token，多端会话互不覆盖。
     */
    @Override
    public String login(Long userId, SystemLoginSessionPolicy policy) {
        SaLoginParameter config = SaLoginParameter.create()
                .setExtra("system-user", true)
                .setTimeout(policy.timeoutSeconds())
                .setActiveTimeout(policy.activeTimeoutSeconds())
                .setIsConcurrent(policy.concurrent())
                .setIsShare(policy.shareToken());
        StpUtil.login(userId, config);
        return StpUtil.getTokenValue();
    }

    /** 当前退出只影响当前客户端 Token。 */
    @Override
    public void logoutCurrentToken() {
        StpUtil.logoutByTokenValue(StpUtil.getTokenValue());
    }

    /** 强制下线场景注销目标账号的全部控制台 Token。 */
    @Override
    public void logoutAllTokens(Long userId) {
        StpUtil.logout(userId);
    }

    /**
     * Sa-Token 不提供直接排除当前 Token 的账号注销，逐个注销其他 Token 可保留当前改密流程。
     */
    @Override
    public void logoutOtherTokens(Long userId) {
        String currentToken = StpUtil.getTokenValue();
        StpUtil.getStpLogic().getTokenValueListByLoginId(userId).stream()
                .filter(token -> !token.equals(currentToken))
                .forEach(token -> StpUtil.logoutByTokenValue(token));
    }

    /** 返回 Sa-Token 当前登录用户主键。 */
    @Override
    public Long currentUserId() {
        return StpUtil.getLoginIdAsLong();
    }
}
