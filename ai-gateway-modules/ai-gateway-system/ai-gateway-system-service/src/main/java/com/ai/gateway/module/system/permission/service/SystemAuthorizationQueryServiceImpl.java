package com.ai.gateway.module.system.permission.service;

import com.ai.gateway.module.system.permission.dal.mapper.SystemPermissionMapper;
import com.ai.gateway.module.system.role.dal.mapper.SystemRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 数据库实时授权实现，不缓存角色或权限，保证授权变化下一请求生效。
 */
@Service
@RequiredArgsConstructor
public class SystemAuthorizationQueryServiceImpl implements SystemAuthorizationQueryService {
    /** 超级管理员角色编码。 */
    private static final String SUPER_ADMIN = "super_admin";
    /** Sa-Token 全权限标识。 */
    private static final String ALL_PERMISSIONS = "*";
    /** 角色查询 Mapper。 */
    private final SystemRoleMapper roleMapper;
    /** 权限查询 Mapper。 */
    private final SystemPermissionMapper permissionMapper;

    /** 每次直接查询启用角色。 */
    @Override
    public List<String> getEnabledRoleCodes(Long userId) {
        return roleMapper.selectEnabledCodesByUserId(userId);
    }

    /** 超级管理员映射为全权限，其他用户读取权限关系并集。 */
    @Override
    public List<String> getPermissionCodes(Long userId) {
        List<String> roles = getEnabledRoleCodes(userId);
        if (roles.contains(SUPER_ADMIN)) {
            return List.of(ALL_PERMISSIONS);
        }
        return permissionMapper.selectCodesByEnabledUserId(userId);
    }
}
