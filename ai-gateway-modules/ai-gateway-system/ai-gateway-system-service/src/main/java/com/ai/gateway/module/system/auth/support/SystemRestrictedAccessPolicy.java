package com.ai.gateway.module.system.auth.support;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.starter.web.auth.SystemAuthenticationAccessPolicy;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import com.ai.gateway.module.system.user.dal.mapper.SystemUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 控制台受限登录态访问策略，供 Task 3 全局请求门禁复用。
 *
 * <p>策略每次读取用户状态，确保禁用用户不依赖 Redis 注销结果；首次改密用户仅能访问
 * 身份查询、改密和退出端点。</p>
 */
@Component
@RequiredArgsConstructor
public class SystemRestrictedAccessPolicy implements SystemAuthenticationAccessPolicy {
    /** 允许受限登录态访问的精确认证路径，覆盖公共前缀处理前后两种调用位置。 */
    private static final Set<String> RESTRICTED_ALLOWED_PATHS = Set.of(
            "/system/auth/me", "/system/auth/change-password", "/system/auth/logout",
            "/admin/system/auth/me", "/admin/system/auth/change-password", "/admin/system/auth/logout");
    /** 用户 Mapper。 */
    private final SystemUserMapper userMapper;

    /**
     * 校验当前用户数据库状态及首次改密访问边界。
     *
     * @param userId 当前用户 ID
     * @param requestPath 当前请求路径
     */
    @Override
    public void checkAccess(Long userId, String requestPath) {
        SystemUserDO user = userMapper.selectById(userId);
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())) {
            throw exception(GlobalErrorCodeConstants.UNAUTHORIZED, "登录状态已失效");
        }
        if (!Boolean.TRUE.equals(user.getForcePasswordChange()) || isRestrictedPathAllowed(requestPath)) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.FORBIDDEN, "首次登录必须先修改密码");
    }

    /** 判断请求是否属于受限登录态仍可访问的认证自助端点。 */
    private boolean isRestrictedPathAllowed(String requestPath) {
        return RESTRICTED_ALLOWED_PATHS.contains(requestPath);
    }
}
