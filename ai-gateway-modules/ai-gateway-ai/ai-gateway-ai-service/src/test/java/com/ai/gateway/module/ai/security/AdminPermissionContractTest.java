/*
 * 业务定位：固定管理端动作与权限码的服务端契约，防止新增或调整路由时遗漏授权。
 * 适用于系统域与 AI 域 Controller 的反射级快速校验，不替代 HTTP 黑盒鉴权测试。
 */
package com.ai.gateway.module.ai.security;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import cn.dev33.satoken.annotation.SaCheckRole;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 管理端权限注解契约测试，以 PRD 的逐动作权限表为唯一映射依据。
 */
class AdminPermissionContractTest {
    /**
     * AI 管理端每个公开动作必须声明对应的固定权限码。
     */
    @Test
    void aiAdminActionsShouldUseFixedPermissionCodes() throws Exception {
        Map<String, Map<String, String>> contracts = new LinkedHashMap<>();
        contracts.put("com.ai.gateway.module.ai.audit.controller.admin.AdminAiMcpAuditController",
                methods("page", AI_AUDIT_READ, "get", AI_AUDIT_READ));
        contracts.put("com.ai.gateway.module.ai.dashboard.controller.admin.AdminAiDashboardController",
                methods("overview", AI_DASHBOARD_READ));
        contracts.put("com.ai.gateway.module.ai.project.controller.admin.AdminAiProjectController",
                methods("page", AI_PROJECT_READ, "get", AI_PROJECT_READ, "create", AI_PROJECT_CREATE,
                        "update", AI_PROJECT_UPDATE, "updateStatus", AI_PROJECT_UPDATE_STATUS));
        contracts.put("com.ai.gateway.module.ai.scenario.controller.admin.AdminAiScenarioController",
                methods("page", AI_SCENARIO_READ, "get", AI_SCENARIO_READ, "create", AI_SCENARIO_CREATE,
                        "update", AI_SCENARIO_UPDATE, "updateStatus", AI_SCENARIO_UPDATE_STATUS));
        contracts.put("com.ai.gateway.module.ai.relation.controller.admin.AdminAiProjectScenarioRelController",
                methods("list", AI_PROJECT_READ, "sync", AI_PROJECT_ASSIGN_SCENARIO,
                        "bind", AI_PROJECT_ASSIGN_SCENARIO, "unbind", AI_PROJECT_ASSIGN_SCENARIO));
        contracts.put("com.ai.gateway.module.ai.relation.controller.admin.AdminAiScenarioCapabilityRelController",
                methods("list", AI_SCENARIO_READ, "bind", AI_SCENARIO_ASSIGN_CAPABILITY,
                        "updatePriority", AI_SCENARIO_ASSIGN_CAPABILITY,
                        "unbind", AI_SCENARIO_ASSIGN_CAPABILITY));
        contracts.put("com.ai.gateway.module.ai.capability.controller.admin.AdminAiCapabilityController",
                methods("page", AI_CAPABILITY_READ, "get", AI_CAPABILITY_READ, "create", AI_CAPABILITY_CREATE,
                        "update", AI_CAPABILITY_UPDATE, "updateStatus", AI_CAPABILITY_UPDATE_STATUS,
                        "listResources", AI_CAPABILITY_READ, "bindResource", AI_CAPABILITY_ASSIGN_RESOURCE,
                        "unbindResource", AI_CAPABILITY_ASSIGN_RESOURCE,
                        "updateResourcePriority", AI_CAPABILITY_ASSIGN_RESOURCE));
        contracts.put("com.ai.gateway.module.ai.mcp.server.controller.admin.AdminAiMcpServerController",
                methods("page", AI_MCP_SERVER_READ, "get", AI_MCP_SERVER_READ, "create", AI_MCP_SERVER_CREATE,
                        "update", AI_MCP_SERVER_UPDATE, "updateStatus", AI_MCP_SERVER_UPDATE_STATUS,
                        "syncTools", AI_MCP_SERVER_SYNC, "listTools", AI_MCP_SERVER_READ,
                        "deleteImpact", AI_MCP_SERVER_READ, "delete", AI_MCP_SERVER_DELETE));
        contracts.put("com.ai.gateway.module.ai.skill.source.controller.admin.AdminAiInstalledSkillController",
                methods("list", AI_SKILL_READ, "updateFile", AI_SKILL_EDIT));
        contracts.put("com.ai.gateway.module.ai.skill.source.controller.admin.AdminAiSkillDraftController",
                methods("create", AI_SKILL_EDIT, "upsertFile", AI_SKILL_EDIT, "deleteFile", AI_SKILL_EDIT,
                        "publish", AI_SKILL_PUBLISH));
        contracts.put("com.ai.gateway.module.ai.skill.source.controller.admin.AdminAiSkillSourceController",
                methods("importGithub", AI_SKILL_IMPORT, "get", AI_SKILL_READ, "list", AI_SKILL_READ,
                        "entries", AI_SKILL_READ, "checkUpdate", AI_SKILL_CHECK_UPDATE,
                        "applyUpdate", AI_SKILL_APPLY_UPDATE, "rollback", AI_SKILL_ROLLBACK));
        contracts.put("com.ai.gateway.module.ai.mcp.token.controller.admin.AdminAiMcpAccessTokenController",
                methods("pageAll", AI_MCP_TOKEN_MANAGE_ALL, "disableAny", AI_MCP_TOKEN_MANAGE_ALL));
        contracts.put("com.ai.gateway.module.ai.task.controller.admin.AdminAiContextDebugController",
                methods("prepare", AI_CONTEXT_PREPARE));

        assertContracts(contracts);
    }

    /**
     * 系统管理动作同样必须逐动作授权，认证自助接口由全局登录门禁负责。
     */
    @Test
    void systemAdminActionsShouldUseFixedPermissionCodes() throws Exception {
        Map<String, Map<String, String>> contracts = new LinkedHashMap<>();
        contracts.put("com.ai.gateway.module.system.user.controller.admin.AdminSystemUserController",
                methods("page", SYSTEM_USER_READ, "get", SYSTEM_USER_READ, "create", SYSTEM_USER_CREATE,
                        "update", SYSTEM_USER_UPDATE, "updateStatus", SYSTEM_USER_UPDATE_STATUS,
                        "resetPassword", SYSTEM_USER_RESET_PASSWORD, "assignRoles", SYSTEM_USER_ASSIGN_ROLE));
        contracts.put("com.ai.gateway.module.system.role.controller.admin.AdminSystemRoleController",
                methods("page", SYSTEM_ROLE_READ, "get", SYSTEM_ROLE_READ, "create", SYSTEM_ROLE_CREATE,
                        "update", SYSTEM_ROLE_UPDATE, "updateStatus", SYSTEM_ROLE_UPDATE_STATUS,
                        "delete", SYSTEM_ROLE_DELETE, "permissions", SYSTEM_ROLE_ASSIGN_PERMISSION));
        contracts.put("com.ai.gateway.module.system.permission.controller.admin.AdminSystemPermissionController",
                methods("list", SYSTEM_PERMISSION_READ));
        contracts.put("com.ai.gateway.module.system.audit.controller.admin.AdminSystemAuditController",
                methods("page", SYSTEM_AUDIT_READ, "get", SYSTEM_AUDIT_READ, "clear", SYSTEM_AUDIT_CLEAR));

        assertContracts(contracts);
    }

    /**
     * 标签目录没有独立权限码，仅允许需要 AI 配置读取能力的操作者访问。
     */
    @Test
    void systemTagListShouldRequireAnyAiConfigurationReadPermission() throws Exception {
        Method method = findMethod("com.ai.gateway.module.system.tag.controller.admin.AdminSystemTagController", "list");
        SaCheckPermission annotation = method.getAnnotation(SaCheckPermission.class);

        assertNotNull(annotation);
        assertEquals(SaMode.OR, annotation.mode());
        assertEquals(Set.of(AI_PROJECT_READ, AI_SCENARIO_READ, AI_SKILL_READ,
                AI_CAPABILITY_READ, AI_MCP_SERVER_READ), Set.of(annotation.value()));
    }

    /** 清空系统审计属于高风险动作，除权限外还必须限制为超级管理员角色。 */
    @Test
    void systemAuditClearShouldRequireSuperAdminRole() throws Exception {
        Method method = findMethod(
                "com.ai.gateway.module.system.audit.controller.admin.AdminSystemAuditController", "clear");
        SaCheckRole annotation = method.getAnnotation(SaCheckRole.class);

        assertNotNull(annotation);
        assertEquals(Set.of("super_admin"), Set.of(annotation.value()));
    }

    /**
     * 批量断言单权限动作，错误信息保留类名与方法名以便快速定位遗漏。
     */
    private void assertContracts(Map<String, Map<String, String>> contracts) throws Exception {
        for (Map.Entry<String, Map<String, String>> controller : contracts.entrySet()) {
            for (Map.Entry<String, String> action : controller.getValue().entrySet()) {
                Method method = findMethod(controller.getKey(), action.getKey());
                SaCheckPermission annotation = method.getAnnotation(SaCheckPermission.class);
                assertNotNull(annotation, controller.getKey() + "#" + action.getKey() + " 缺少权限注解");
                assertEquals(Set.of(action.getValue()), Set.of(annotation.value()),
                        controller.getKey() + "#" + action.getKey() + " 权限码错误");
            }
        }
    }

    /**
     * 按方法名查找 Controller 动作；当前管理 Controller 不允许同名重载。
     */
    private Method findMethod(String className, String methodName) throws Exception {
        return Class.forName(className).getDeclaredMethods().length == 0
                ? null
                : java.util.Arrays.stream(Class.forName(className).getDeclaredMethods())
                .filter(method -> method.getName().equals(methodName))
                .findFirst()
                .orElseThrow(() -> new NoSuchMethodException(className + "#" + methodName));
    }

    /**
     * 由交替的方法名与权限码构造有序契约，避免测试数据分散。
     */
    private Map<String, String> methods(String... values) {
        Map<String, String> result = new LinkedHashMap<>();
        for (int index = 0; index < values.length; index += 2) {
            result.put(values[index], values[index + 1]);
        }
        return result;
    }
}
