-- 系统审计筛选新增最小用户选项权限，并默认授权给内置审计员。

INSERT INTO system_permission (code, name, description, domain, resource, action, display_order)
VALUES ('system:user:read-options', '读取用户选项', '读取用于受控下拉选择的精简用户列表',
        'system', 'user', 'read-options', 15)
ON CONFLICT (code) DO NOTHING;

INSERT INTO system_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM system_role role
JOIN system_permission permission ON permission.code = 'system:user:read-options'
WHERE role.normalized_code = 'auditor'
ON CONFLICT (role_id, permission_id) DO NOTHING;
