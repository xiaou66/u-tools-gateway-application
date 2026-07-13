-- 系统身份与 RBAC 基础模型。权限目录和内置角色只由版本化迁移维护，避免运行时目录偏离代码校验点。

CREATE TABLE IF NOT EXISTS "system_user" (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(64) NOT NULL,
    normalized_username VARCHAR(64) NOT NULL,
    display_name VARCHAR(128) NOT NULL,
    password_hash VARCHAR(512) NOT NULL,
    enabled BOOLEAN NOT NULL,
    force_password_change BOOLEAN NOT NULL,
    last_login_time TIMESTAMP,
    last_login_ip VARCHAR(64),
    authorization_version INTEGER NOT NULL DEFAULT 0,
    creator_id BIGINT,
    updater_id BIGINT,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_system_user_normalized_username UNIQUE (normalized_username)
);

CREATE TABLE IF NOT EXISTS system_role (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(64) NOT NULL,
    normalized_code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    enabled BOOLEAN NOT NULL,
    built_in BOOLEAN NOT NULL,
    authorization_version INTEGER NOT NULL DEFAULT 0,
    creator_id BIGINT,
    updater_id BIGINT,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_system_role_normalized_code UNIQUE (normalized_code)
);

CREATE TABLE IF NOT EXISTS system_permission (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(128) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512) NOT NULL,
    domain VARCHAR(32) NOT NULL,
    resource VARCHAR(64) NOT NULL,
    action VARCHAR(64) NOT NULL,
    display_order INTEGER NOT NULL,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_system_permission_code UNIQUE (code)
);

CREATE TABLE IF NOT EXISTS system_user_role (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES "system_user"(id),
    role_id BIGINT NOT NULL REFERENCES system_role(id),
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_system_user_role UNIQUE (user_id, role_id)
);

CREATE TABLE IF NOT EXISTS system_role_permission (
    id BIGSERIAL PRIMARY KEY,
    role_id BIGINT NOT NULL REFERENCES system_role(id) ON DELETE CASCADE,
    permission_id BIGINT NOT NULL REFERENCES system_permission(id),
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_system_role_permission UNIQUE (role_id, permission_id)
);

CREATE TABLE IF NOT EXISTS system_operation_audit (
    id BIGSERIAL PRIMARY KEY,
    event_type VARCHAR(64) NOT NULL,
    operator_user_id BIGINT,
    operator_display_snapshot VARCHAR(128),
    target_type VARCHAR(64),
    target_id BIGINT,
    target_display_snapshot VARCHAR(256),
    source_ip VARCHAR(64),
    result_status VARCHAR(32) NOT NULL,
    change_summary TEXT,
    error_summary VARCHAR(1024),
    occurred_at TIMESTAMP NOT NULL,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_system_user_role_role_id ON system_user_role (role_id);
CREATE INDEX IF NOT EXISTS idx_system_role_permission_permission_id ON system_role_permission (permission_id);
CREATE INDEX IF NOT EXISTS idx_system_operation_audit_occurred_at ON system_operation_audit (occurred_at DESC);

INSERT INTO system_role (code, normalized_code, name, description, enabled, built_in)
VALUES
    ('super_admin', 'super_admin', '超级管理员', '系统保底角色，通过框架全权限语义拥有全部权限', TRUE, TRUE),
    ('config_admin', 'config_admin', '配置管理员', '管理 AI 配置并执行上下文调试，不管理系统身份与审计', TRUE, TRUE),
    ('auditor', 'auditor', '审计员', '只读查看运行概览、MCP 审计与系统审计', TRUE, TRUE)
ON CONFLICT (normalized_code) DO NOTHING;

INSERT INTO system_permission (code, name, description, domain, resource, action, display_order)
VALUES
    ('system:user:read', '查看用户', '查看系统用户列表与详情', 'system', 'user', 'read', 10),
    ('system:user:create', '创建用户', '创建系统用户并生成临时密码', 'system', 'user', 'create', 20),
    ('system:user:update', '更新用户资料', '更新用户可修改的基础资料', 'system', 'user', 'update', 30),
    ('system:user:update-status', '启用或禁用用户', '变更系统用户启用状态', 'system', 'user', 'update-status', 40),
    ('system:user:reset-password', '重置用户密码', '重置用户密码并强制首次改密', 'system', 'user', 'reset-password', 50),
    ('system:user:assign-role', '分配用户角色', '替换用户的角色集合', 'system', 'user', 'assign-role', 60),
    ('system:role:read', '查看角色', '查看角色列表、详情及其授权', 'system', 'role', 'read', 70),
    ('system:role:create', '创建角色', '创建自定义角色', 'system', 'role', 'create', 80),
    ('system:role:update', '更新角色', '更新自定义角色名称与说明', 'system', 'role', 'update', 90),
    ('system:role:update-status', '启用或禁用角色', '变更自定义角色启用状态', 'system', 'role', 'update-status', 100),
    ('system:role:delete', '删除角色', '删除符合约束的自定义角色', 'system', 'role', 'delete', 110),
    ('system:role:assign-permission', '分配角色权限', '替换自定义角色的权限集合', 'system', 'role', 'assign-permission', 120),
    ('system:permission:read', '查看权限目录', '查看系统固定只读权限目录', 'system', 'permission', 'read', 130),
    ('system:audit:read', '查看系统审计', '查看身份与授权操作审计', 'system', 'audit', 'read', 140),
    ('system:audit:clear', '清空系统审计', '经二次认证后清空系统操作审计', 'system', 'audit', 'clear', 150),
    ('ai:dashboard:read', '查看运行概览', '查看 AI Gateway 运行概览', 'ai', 'dashboard', 'read', 160),
    ('ai:audit:read', '查看 MCP 审计', '查看 MCP 工具调用审计', 'ai', 'audit', 'read', 170),
    ('ai:project:read', '查看项目', '查看项目列表与详情', 'ai', 'project', 'read', 180),
    ('ai:project:create', '创建项目', '创建 AI 项目', 'ai', 'project', 'create', 190),
    ('ai:project:update', '更新项目', '更新 AI 项目配置', 'ai', 'project', 'update', 200),
    ('ai:project:update-status', '启用或禁用项目', '变更 AI 项目状态', 'ai', 'project', 'update-status', 210),
    ('ai:project:assign-scenario', '配置项目场景关系', '配置项目关联场景', 'ai', 'project', 'assign-scenario', 220),
    ('ai:scenario:read', '查看场景', '查看场景列表与详情', 'ai', 'scenario', 'read', 230),
    ('ai:scenario:create', '创建场景', '创建 AI 场景', 'ai', 'scenario', 'create', 240),
    ('ai:scenario:update', '更新场景', '更新 AI 场景配置', 'ai', 'scenario', 'update', 250),
    ('ai:scenario:update-status', '启用或禁用场景', '变更 AI 场景状态', 'ai', 'scenario', 'update-status', 260),
    ('ai:scenario:assign-capability', '配置场景能力关系', '配置场景关联能力', 'ai', 'scenario', 'assign-capability', 270),
    ('ai:skill:read', '查看技能', '查看技能来源、条目与安装状态', 'ai', 'skill', 'read', 280),
    ('ai:skill:import', '导入技能', '导入或安装技能', 'ai', 'skill', 'import', 290),
    ('ai:skill:edit', '编辑技能', '编辑技能草稿与本地覆盖', 'ai', 'skill', 'edit', 300),
    ('ai:skill:check-update', '检查技能更新', '检查技能来源更新', 'ai', 'skill', 'check-update', 310),
    ('ai:skill:apply-update', '应用技能更新', '应用已确认的技能更新', 'ai', 'skill', 'apply-update', 320),
    ('ai:skill:publish', '发布技能', '发布技能草稿版本', 'ai', 'skill', 'publish', 330),
    ('ai:skill:rollback', '回滚技能', '回滚已安装技能版本', 'ai', 'skill', 'rollback', 340),
    ('ai:capability:read', '查看能力', '查看能力列表与详情', 'ai', 'capability', 'read', 350),
    ('ai:capability:create', '创建能力', '创建 AI 能力', 'ai', 'capability', 'create', 360),
    ('ai:capability:update', '更新能力', '更新 AI 能力配置', 'ai', 'capability', 'update', 370),
    ('ai:capability:update-status', '启用或禁用能力', '变更 AI 能力状态', 'ai', 'capability', 'update-status', 380),
    ('ai:capability:assign-resource', '配置能力资源关系', '配置能力关联资源', 'ai', 'capability', 'assign-resource', 390),
    ('ai:mcp-server:read', '查看 MCP Server', '查看 MCP Server 列表与详情', 'ai', 'mcp-server', 'read', 400),
    ('ai:mcp-server:create', '创建 MCP Server', '创建 MCP Server', 'ai', 'mcp-server', 'create', 410),
    ('ai:mcp-server:update', '更新 MCP Server', '更新 MCP Server 配置', 'ai', 'mcp-server', 'update', 420),
    ('ai:mcp-server:update-status', '启用或禁用 MCP Server', '变更 MCP Server 状态', 'ai', 'mcp-server', 'update-status', 430),
    ('ai:mcp-server:sync', '同步 MCP 工具', '从 MCP Server 同步工具目录', 'ai', 'mcp-server', 'sync', 440),
    ('ai:mcp-server:delete', '删除 MCP Server', '删除符合约束的 MCP Server', 'ai', 'mcp-server', 'delete', 450),
    ('ai:mcp-token:manage-all', '管理全部用户 MCP Token', '查看全部 Token 元数据并禁用 Token', 'ai', 'mcp-token', 'manage-all', 460),
    ('ai:context:prepare', '执行上下文调试', '执行上下文准备与调试', 'ai', 'context', 'prepare', 470)
ON CONFLICT (code) DO NOTHING;

WITH role_permission_codes(role_code, permission_code) AS (
    VALUES
        ('config_admin', 'ai:dashboard:read'),
        ('config_admin', 'ai:context:prepare'),
        ('config_admin', 'ai:project:read'),
        ('config_admin', 'ai:project:create'),
        ('config_admin', 'ai:project:update'),
        ('config_admin', 'ai:project:update-status'),
        ('config_admin', 'ai:project:assign-scenario'),
        ('config_admin', 'ai:scenario:read'),
        ('config_admin', 'ai:scenario:create'),
        ('config_admin', 'ai:scenario:update'),
        ('config_admin', 'ai:scenario:update-status'),
        ('config_admin', 'ai:scenario:assign-capability'),
        ('config_admin', 'ai:skill:read'),
        ('config_admin', 'ai:skill:import'),
        ('config_admin', 'ai:skill:edit'),
        ('config_admin', 'ai:skill:check-update'),
        ('config_admin', 'ai:skill:apply-update'),
        ('config_admin', 'ai:skill:publish'),
        ('config_admin', 'ai:skill:rollback'),
        ('config_admin', 'ai:capability:read'),
        ('config_admin', 'ai:capability:create'),
        ('config_admin', 'ai:capability:update'),
        ('config_admin', 'ai:capability:update-status'),
        ('config_admin', 'ai:capability:assign-resource'),
        ('config_admin', 'ai:mcp-server:read'),
        ('config_admin', 'ai:mcp-server:create'),
        ('config_admin', 'ai:mcp-server:update'),
        ('config_admin', 'ai:mcp-server:update-status'),
        ('config_admin', 'ai:mcp-server:sync'),
        ('config_admin', 'ai:mcp-server:delete'),
        ('auditor', 'ai:dashboard:read'),
        ('auditor', 'ai:audit:read'),
        ('auditor', 'system:audit:read')
)
INSERT INTO system_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM role_permission_codes mapping
JOIN system_role role ON role.normalized_code = mapping.role_code
JOIN system_permission permission ON permission.code = mapping.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;

COMMENT ON TABLE "system_user" IS '控制台真实用户身份，不提供物理删除能力';
COMMENT ON TABLE system_role IS '权限的可管理集合，内置角色不可删除';
COMMENT ON TABLE system_permission IS '与代码校验点对应的只读固定权限目录';
COMMENT ON TABLE system_operation_audit IS '身份与授权管理操作的脱敏审计记录';
