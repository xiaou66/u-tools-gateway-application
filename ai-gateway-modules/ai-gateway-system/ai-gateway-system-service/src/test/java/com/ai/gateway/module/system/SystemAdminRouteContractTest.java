package com.ai.gateway.module.system;

import com.ai.gateway.module.system.audit.controller.admin.AdminSystemAuditController;
import com.ai.gateway.module.system.audit.service.SystemAuditService;
import com.ai.gateway.module.system.auth.controller.admin.AdminSystemAuthController;
import com.ai.gateway.module.system.auth.service.SystemAuthService;
import com.ai.gateway.module.system.auth.support.SystemAuthSessionManager;
import com.ai.gateway.module.system.permission.controller.admin.AdminSystemPermissionController;
import com.ai.gateway.module.system.permission.service.SystemPermissionCatalogService;
import com.ai.gateway.module.system.role.controller.admin.AdminSystemRoleController;
import com.ai.gateway.module.system.role.service.SystemRoleService;
import com.ai.gateway.module.system.user.controller.admin.AdminSystemUserController;
import com.ai.gateway.module.system.user.service.SystemUserService;
import com.ai.gateway.starter.web.WebAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * 系统后台路由契约测试，验证统一 Web 前缀规则实际生成 `/admin/system/**` 路由。
 */
class SystemAdminRouteContractTest {
    /** 五组新增系统 Controller 必须全部进入后台前缀命名空间。 */
    @Test
    void shouldExposeAllSystemRoutesUnderAdminPrefix() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(WebMvcAutoConfiguration.class, WebAutoConfiguration.class))
                .withBean(SystemAuditService.class, () -> mock(SystemAuditService.class))
                .withBean(SystemAuthService.class, () -> mock(SystemAuthService.class))
                .withBean(SystemAuthSessionManager.class, () -> mock(SystemAuthSessionManager.class))
                .withBean(SystemPermissionCatalogService.class, () -> mock(SystemPermissionCatalogService.class))
                .withBean(SystemRoleService.class, () -> mock(SystemRoleService.class))
                .withBean(SystemUserService.class, () -> mock(SystemUserService.class))
                .withBean(AdminSystemAuditController.class)
                .withBean(AdminSystemAuthController.class)
                .withBean(AdminSystemPermissionController.class)
                .withBean(AdminSystemRoleController.class)
                .withBean(AdminSystemUserController.class)
                .run(context -> {
                    RequestMappingHandlerMapping mapping = context.getBean(RequestMappingHandlerMapping.class);
                    Set<String> paths = mapping.getHandlerMethods().keySet().stream()
                            .flatMap(info -> patterns(info).stream())
                            .collect(Collectors.toSet());

                    expectedPaths().forEach(path -> assertTrue(paths.contains(path), "缺少后台路由：" + path));
                });
    }

    /** 提取 Spring 6 或兼容模式下的路由集合。 */
    private Set<String> patterns(RequestMappingInfo info) {
        if (info.getPathPatternsCondition() != null) {
            return info.getPathPatternsCondition().getPatternValues();
        }
        return info.getPatternsCondition().getPatterns();
    }

    /** 返回 Task 2 固定后台路由集合。 */
    private Set<String> expectedPaths() {
        return Set.of(
                "/admin/system/auth/login", "/admin/system/auth/logout", "/admin/system/auth/me",
                "/admin/system/auth/change-password", "/admin/system/users/page", "/admin/system/users/get",
                "/admin/system/users/create", "/admin/system/users/update", "/admin/system/users/update-status",
                "/admin/system/users/reset-password", "/admin/system/users/roles", "/admin/system/roles/page",
                "/admin/system/roles/get", "/admin/system/roles/create", "/admin/system/roles/update",
                "/admin/system/roles/update-status", "/admin/system/roles/delete", "/admin/system/roles/permissions",
                "/admin/system/permissions/list", "/admin/system/audit-logs/page",
                "/admin/system/audit-logs/get", "/admin/system/audit-logs/clear");
    }
}
