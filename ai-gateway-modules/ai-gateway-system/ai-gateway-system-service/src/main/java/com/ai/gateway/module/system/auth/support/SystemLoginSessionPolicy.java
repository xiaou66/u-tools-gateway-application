package com.ai.gateway.module.system.auth.support;

/**
 * 控制台固定登录会话策略，集中定义 Sa-Token 生命周期与多端语义。
 */
public final class SystemLoginSessionPolicy {
    /** Token 最长有效 12 小时。 */
    private static final long TIMEOUT_SECONDS = 12 * 60 * 60L;
    /** 连续 30 分钟无请求后失效。 */
    private static final long ACTIVE_TIMEOUT_SECONDS = 30 * 60L;

    /** 固定策略不允许调用方按请求覆盖安全生命周期。 */
    private SystemLoginSessionPolicy() {
    }

    /** 创建控制台固定会话策略。 */
    public static SystemLoginSessionPolicy consoleDefault() {
        return new SystemLoginSessionPolicy();
    }

    /** 返回 Token 最长有效秒数。 */
    public long timeoutSeconds() {
        return TIMEOUT_SECONDS;
    }

    /** 返回无操作失效秒数。 */
    public long activeTimeoutSeconds() {
        return ACTIVE_TIMEOUT_SECONDS;
    }

    /** 控制台允许同账号多端会话并存。 */
    public boolean concurrent() {
        return true;
    }

    /** 多端登录必须生成独立 Token，普通退出才不会影响其他设备。 */
    public boolean shareToken() {
        return false;
    }
}
