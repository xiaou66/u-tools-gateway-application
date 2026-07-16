package com.ai.gateway.module.system.api.permission;

import java.util.Set;

/**
 * 系统固定权限码目录，作为数据库预置、后端鉴权与前端展示的稳定契约。
 *
 * <p>权限只能通过版本化迁移扩充，运行时不得创建未对应真实代码校验点的权限。</p>
 */
public final class SystemPermissionCodes {
    /** 查看用户。 */
    public static final String SYSTEM_USER_READ = "system:user:read";
    /** 读取用于下拉选择的精简用户选项。 */
    public static final String SYSTEM_USER_READ_OPTIONS = "system:user:read-options";
    /** 创建用户。 */
    public static final String SYSTEM_USER_CREATE = "system:user:create";
    /** 更新用户资料。 */
    public static final String SYSTEM_USER_UPDATE = "system:user:update";
    /** 启用或禁用用户。 */
    public static final String SYSTEM_USER_UPDATE_STATUS = "system:user:update-status";
    /** 重置用户密码。 */
    public static final String SYSTEM_USER_RESET_PASSWORD = "system:user:reset-password";
    /** 分配用户角色。 */
    public static final String SYSTEM_USER_ASSIGN_ROLE = "system:user:assign-role";
    /** 查看角色。 */
    public static final String SYSTEM_ROLE_READ = "system:role:read";
    /** 创建角色。 */
    public static final String SYSTEM_ROLE_CREATE = "system:role:create";
    /** 更新角色。 */
    public static final String SYSTEM_ROLE_UPDATE = "system:role:update";
    /** 启用或禁用角色。 */
    public static final String SYSTEM_ROLE_UPDATE_STATUS = "system:role:update-status";
    /** 删除角色。 */
    public static final String SYSTEM_ROLE_DELETE = "system:role:delete";
    /** 分配角色权限。 */
    public static final String SYSTEM_ROLE_ASSIGN_PERMISSION = "system:role:assign-permission";
    /** 查看权限目录。 */
    public static final String SYSTEM_PERMISSION_READ = "system:permission:read";
    /** 查看系统审计。 */
    public static final String SYSTEM_AUDIT_READ = "system:audit:read";
    /** 清空系统审计。 */
    public static final String SYSTEM_AUDIT_CLEAR = "system:audit:clear";
    /** 查看运行概览。 */
    public static final String AI_DASHBOARD_READ = "ai:dashboard:read";
    /** 查看 MCP 审计。 */
    public static final String AI_AUDIT_READ = "ai:audit:read";
    /** 查看项目。 */
    public static final String AI_PROJECT_READ = "ai:project:read";
    /** 创建项目。 */
    public static final String AI_PROJECT_CREATE = "ai:project:create";
    /** 更新项目。 */
    public static final String AI_PROJECT_UPDATE = "ai:project:update";
    /** 启用或禁用项目。 */
    public static final String AI_PROJECT_UPDATE_STATUS = "ai:project:update-status";
    /** 配置项目场景关系。 */
    public static final String AI_PROJECT_ASSIGN_SCENARIO = "ai:project:assign-scenario";
    /** 查看场景。 */
    public static final String AI_SCENARIO_READ = "ai:scenario:read";
    /** 创建场景。 */
    public static final String AI_SCENARIO_CREATE = "ai:scenario:create";
    /** 更新场景。 */
    public static final String AI_SCENARIO_UPDATE = "ai:scenario:update";
    /** 启用或禁用场景。 */
    public static final String AI_SCENARIO_UPDATE_STATUS = "ai:scenario:update-status";
    /** 配置场景能力关系。 */
    public static final String AI_SCENARIO_ASSIGN_CAPABILITY = "ai:scenario:assign-capability";
    /** 查看技能。 */
    public static final String AI_SKILL_READ = "ai:skill:read";
    /** 导入技能。 */
    public static final String AI_SKILL_IMPORT = "ai:skill:import";
    /** 编辑技能。 */
    public static final String AI_SKILL_EDIT = "ai:skill:edit";
    /** 检查技能更新。 */
    public static final String AI_SKILL_CHECK_UPDATE = "ai:skill:check-update";
    /** 应用技能更新。 */
    public static final String AI_SKILL_APPLY_UPDATE = "ai:skill:apply-update";
    /** 发布技能。 */
    public static final String AI_SKILL_PUBLISH = "ai:skill:publish";
    /** 回滚技能。 */
    public static final String AI_SKILL_ROLLBACK = "ai:skill:rollback";
    /** 查看能力。 */
    public static final String AI_CAPABILITY_READ = "ai:capability:read";
    /** 创建能力。 */
    public static final String AI_CAPABILITY_CREATE = "ai:capability:create";
    /** 更新能力。 */
    public static final String AI_CAPABILITY_UPDATE = "ai:capability:update";
    /** 启用或禁用能力。 */
    public static final String AI_CAPABILITY_UPDATE_STATUS = "ai:capability:update-status";
    /** 配置能力资源关系。 */
    public static final String AI_CAPABILITY_ASSIGN_RESOURCE = "ai:capability:assign-resource";
    /** 查看 MCP Server。 */
    public static final String AI_MCP_SERVER_READ = "ai:mcp-server:read";
    /** 创建 MCP Server。 */
    public static final String AI_MCP_SERVER_CREATE = "ai:mcp-server:create";
    /** 更新 MCP Server。 */
    public static final String AI_MCP_SERVER_UPDATE = "ai:mcp-server:update";
    /** 启用或禁用 MCP Server。 */
    public static final String AI_MCP_SERVER_UPDATE_STATUS = "ai:mcp-server:update-status";
    /** 同步 MCP 工具。 */
    public static final String AI_MCP_SERVER_SYNC = "ai:mcp-server:sync";
    /** 删除 MCP Server。 */
    public static final String AI_MCP_SERVER_DELETE = "ai:mcp-server:delete";
    /** 管理全部用户 MCP Token。 */
    public static final String AI_MCP_TOKEN_MANAGE_ALL = "ai:mcp-token:manage-all";
    /** 执行上下文调试。 */
    public static final String AI_CONTEXT_PREPARE = "ai:context:prepare";

    /**
     * 全部固定权限码，只读集合用于契约校验和权限目录同步。
     */
    public static final Set<String> ALL = Set.of(
            SYSTEM_USER_READ, SYSTEM_USER_READ_OPTIONS, SYSTEM_USER_CREATE, SYSTEM_USER_UPDATE,
            SYSTEM_USER_UPDATE_STATUS,
            SYSTEM_USER_RESET_PASSWORD, SYSTEM_USER_ASSIGN_ROLE, SYSTEM_ROLE_READ, SYSTEM_ROLE_CREATE,
            SYSTEM_ROLE_UPDATE, SYSTEM_ROLE_UPDATE_STATUS, SYSTEM_ROLE_DELETE, SYSTEM_ROLE_ASSIGN_PERMISSION,
            SYSTEM_PERMISSION_READ, SYSTEM_AUDIT_READ, SYSTEM_AUDIT_CLEAR, AI_DASHBOARD_READ, AI_AUDIT_READ,
            AI_PROJECT_READ, AI_PROJECT_CREATE, AI_PROJECT_UPDATE, AI_PROJECT_UPDATE_STATUS,
            AI_PROJECT_ASSIGN_SCENARIO, AI_SCENARIO_READ, AI_SCENARIO_CREATE, AI_SCENARIO_UPDATE,
            AI_SCENARIO_UPDATE_STATUS, AI_SCENARIO_ASSIGN_CAPABILITY, AI_SKILL_READ, AI_SKILL_IMPORT,
            AI_SKILL_EDIT, AI_SKILL_CHECK_UPDATE, AI_SKILL_APPLY_UPDATE, AI_SKILL_PUBLISH, AI_SKILL_ROLLBACK,
            AI_CAPABILITY_READ, AI_CAPABILITY_CREATE, AI_CAPABILITY_UPDATE, AI_CAPABILITY_UPDATE_STATUS,
            AI_CAPABILITY_ASSIGN_RESOURCE, AI_MCP_SERVER_READ, AI_MCP_SERVER_CREATE, AI_MCP_SERVER_UPDATE,
            AI_MCP_SERVER_UPDATE_STATUS, AI_MCP_SERVER_SYNC, AI_MCP_SERVER_DELETE, AI_MCP_TOKEN_MANAGE_ALL,
            AI_CONTEXT_PREPARE);

    /**
     * 工具类不允许实例化。
     */
    private SystemPermissionCodes() {
    }
}
