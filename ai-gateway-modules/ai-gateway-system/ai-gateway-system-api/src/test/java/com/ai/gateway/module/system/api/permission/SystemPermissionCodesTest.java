package com.ai.gateway.module.system.api.permission;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 系统权限码契约测试，确保数据库、后端鉴权和前端入口共享同一组稳定标识。
 */
class SystemPermissionCodesTest {
    /**
     * 权限目录必须与 PRD 固定清单逐字一致，避免遗漏校验点或引入运行时权限。
     */
    @Test
    void all_shouldContainExactlyTheFixedPermissionCatalog() {
        Set<String> expected = Set.of(
                "system:user:read", "system:user:read-options", "system:user:create", "system:user:update",
                "system:user:update-status", "system:user:reset-password", "system:user:assign-role",
                "system:role:read", "system:role:create", "system:role:update",
                "system:role:update-status", "system:role:delete", "system:role:assign-permission",
                "system:permission:read", "system:audit:read", "system:audit:clear",
                "ai:dashboard:read", "ai:audit:read",
                "ai:project:read", "ai:project:create", "ai:project:update",
                "ai:project:update-status", "ai:project:assign-scenario",
                "ai:scenario:read", "ai:scenario:create", "ai:scenario:update",
                "ai:scenario:update-status", "ai:scenario:assign-capability",
                "ai:skill:read", "ai:skill:import", "ai:skill:edit", "ai:skill:check-update",
                "ai:skill:apply-update", "ai:skill:publish", "ai:skill:rollback",
                "ai:capability:read", "ai:capability:create", "ai:capability:update",
                "ai:capability:update-status", "ai:capability:assign-resource",
                "ai:mcp-server:read", "ai:mcp-server:create", "ai:mcp-server:update",
                "ai:mcp-server:update-status", "ai:mcp-server:sync", "ai:mcp-server:delete",
                "ai:mcp-token:manage-all", "ai:context:prepare");

        assertEquals(expected, SystemPermissionCodes.ALL);
    }
}
