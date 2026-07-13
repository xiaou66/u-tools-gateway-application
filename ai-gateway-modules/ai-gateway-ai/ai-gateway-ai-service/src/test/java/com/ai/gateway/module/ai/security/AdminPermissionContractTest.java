/*
 * 业务定位：自动发现全部管理端动作并固定服务端授权覆盖率，防止新增接口遗漏权限声明。
 */
package com.ai.gateway.module.ai.security;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaCheckRole;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.util.ClassUtils;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 管理端权限自动发现契约测试。 */
class AdminPermissionContractTest {
    /**
     * 认证自助动作由全局登录门禁保护；登录是唯一匿名管理端动作。
     * 该集合只允许身份建立与受限登录态自助处理，不得加入业务 Controller。
     */
    private static final Set<String> AUTHENTICATION_EXCEPTIONS = Set.of(
            "com.ai.gateway.module.system.auth.controller.admin.AdminSystemAuthController#login",
            "com.ai.gateway.module.system.auth.controller.admin.AdminSystemAuthController#logout",
            "com.ai.gateway.module.system.auth.controller.admin.AdminSystemAuthController#me",
            "com.ai.gateway.module.system.auth.controller.admin.AdminSystemAuthController#changePassword");

    /** 所有管理端公开动作必须声明具体权限或更严格的角色约束。 */
    @Test
    void everyAdminRequestMappingShouldDeclareAuthorization() {
        List<String> missing = scanAdminControllers().stream()
                .flatMap(controller -> requestMethods(controller).stream())
                .filter(method -> !AUTHENTICATION_EXCEPTIONS.contains(actionId(method)))
                .filter(method -> !hasAuthorization(method))
                .map(this::actionId)
                .sorted()
                .toList();

        assertEquals(List.of(), missing, "以下管理端动作缺少权限或角色约束");
    }

    /** 扫描生产模块中的全部管理端 RestController。 */
    private List<Class<?>> scanAdminControllers() {
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        List<Class<?>> controllers = new ArrayList<>();
        scanner.findCandidateComponents("com.ai.gateway.module").stream()
                .map(definition -> definition.getBeanClassName())
                .filter(className -> className != null && className.contains(".controller.admin."))
                .map(className -> ClassUtils.resolveClassName(className, getClass().getClassLoader()))
                .forEach(controllers::add);
        controllers.sort(Comparator.comparing(Class::getName));
        return controllers;
    }

    /** 返回 Controller 上所有公开且具备 RequestMapping 语义的方法。 */
    private List<Method> requestMethods(Class<?> controller) {
        return java.util.Arrays.stream(controller.getMethods())
                .filter(method -> Modifier.isPublic(method.getModifiers()))
                .filter(method -> AnnotatedElementUtils.hasAnnotation(method, RequestMapping.class))
                .toList();
    }

    /** 权限或角色注解可通过组合注解声明，按 Spring 合并注解语义解析。 */
    private boolean hasAuthorization(Method method) {
        return AnnotatedElementUtils.hasAnnotation(method, SaCheckPermission.class)
                || AnnotatedElementUtils.hasAnnotation(method, SaCheckRole.class);
    }

    /** 构造稳定动作标识，失败信息可直接定位到类和方法。 */
    private String actionId(Method method) {
        return method.getDeclaringClass().getName() + "#" + method.getName();
    }
}
