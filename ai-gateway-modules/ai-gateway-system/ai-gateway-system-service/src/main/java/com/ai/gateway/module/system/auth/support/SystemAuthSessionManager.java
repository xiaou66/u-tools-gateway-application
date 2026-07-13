package com.ai.gateway.module.system.auth.support;

/**
 * 控制台会话端口，隔离认证业务与 Sa-Token 静态上下文。
 */
public interface SystemAuthSessionManager {
    /**
     * 创建用户登录态。
     *
     * @param userId 用户 ID
     * @param policy 登录策略
     * @return 新 Token
     */
    String login(Long userId, SystemLoginSessionPolicy policy);

    /** 注销当前请求携带的 Token。 */
    void logoutCurrentToken();

    /**
     * 注销指定用户的全部 Token。
     *
     * @param userId 用户 ID
     */
    void logoutAllTokens(Long userId);

    /**
     * 修改本人密码后仅保留当前 Token。
     *
     * @param userId 用户 ID
     */
    void logoutOtherTokens(Long userId);

    /**
     * 获取当前用户 ID。
     *
     * @return 当前用户 ID
     */
    Long currentUserId();
}
