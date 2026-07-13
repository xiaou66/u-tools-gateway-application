/*
 * 业务定位：为全部管理端路由建立默认登录边界，并把用户状态校验委托给系统身份模块。
 */
package com.ai.gateway.starter.web.auth;

import cn.dev33.satoken.stp.StpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

/** 管理端全局认证拦截器，避免新接口因遗漏登录注解而匿名开放。 */
public class SystemAuthenticationInterceptor implements HandlerInterceptor {
    /** 登录接口是唯一匿名管理端入口。 */
    private static final Set<String> ANONYMOUS_PATHS = Set.of("/admin/system/auth/login");
    /** 系统身份模块提供的实时访问策略。 */
    private final SystemAuthenticationAccessPolicy accessPolicy;

    /** 创建使用指定实时访问策略的认证拦截器。 */
    public SystemAuthenticationInterceptor(SystemAuthenticationAccessPolicy accessPolicy) {
        this.accessPolicy = accessPolicy;
    }

    /** 对非登录管理端请求执行登录、启用状态和首次改密边界校验。 */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String path = request.getRequestURI();
        if ("OPTIONS".equals(request.getMethod()) || ANONYMOUS_PATHS.contains(path)) {
            return true;
        }
        StpUtil.checkLogin();
        accessPolicy.checkAccess(StpUtil.getLoginIdAsLong(), path);
        return true;
    }
}
