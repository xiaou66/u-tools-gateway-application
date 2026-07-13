/*
 * 业务定位：定义控制台登录后的实时访问校验端口，使 Web 基础模块不依赖具体用户存储。
 */
package com.ai.gateway.starter.web.auth;

/** 控制台用户实时访问策略，由系统身份模块提供实现。 */
public interface SystemAuthenticationAccessPolicy {
    /**
     * 校验已登录用户是否可访问当前管理端路径。
     *
     * @param userId 当前用户 ID
     * @param requestPath 请求路径
     */
    void checkAccess(Long userId, String requestPath);
}
