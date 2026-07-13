package com.ai.gateway.module.system.role.service;

import com.ai.gateway.module.system.permission.dal.dataobject.SystemPermissionDO;
import com.ai.gateway.module.system.permission.dal.dataobject.SystemRolePermissionDO;
import com.ai.gateway.module.system.permission.dal.mapper.SystemPermissionMapper;
import com.ai.gateway.module.system.permission.dal.mapper.SystemRolePermissionMapper;
import com.ai.gateway.module.system.role.dal.dataobject.SystemRoleDO;
import com.ai.gateway.module.system.role.dal.mapper.SystemRoleMapper;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRolePageReqVO;
import com.ai.gateway.module.system.user.dal.mapper.SystemUserRoleMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 角色管理事务仓库，集中角色、权限关系和关联用户统计。
 */
@Repository
@RequiredArgsConstructor
public class SystemRoleManagementRepository {
    /** 角色 Mapper。 */
    private final SystemRoleMapper roleMapper;
    /** 角色权限 Mapper。 */
    private final SystemRolePermissionMapper rolePermissionMapper;
    /** 用户角色 Mapper。 */
    private final SystemUserRoleMapper userRoleMapper;
    /** 权限 Mapper 通过 setter 注入以保持构造器参数边界。 */
    private SystemPermissionMapper permissionMapper;

    /** 注入只读权限 Mapper。 */
    @org.springframework.beans.factory.annotation.Autowired
    public void setPermissionMapper(SystemPermissionMapper permissionMapper) {
        this.permissionMapper = permissionMapper;
    }

    /** 按规范化编码查询角色。 */
    public SystemRoleDO findByNormalizedCode(String code) {
        return roleMapper.selectByNormalizedCode(code);
    }

    /** 按主键查询角色。 */
    public SystemRoleDO findRole(Long id) {
        return roleMapper.selectById(id);
    }

    /** 插入角色并返回主键。 */
    public Long insertRole(SystemRoleDO role) {
        roleMapper.insert(role);
        return role.getId();
    }

    /** 更新角色。 */
    public void updateRole(SystemRoleDO role) {
        roleMapper.updateById(role);
    }

    /** 删除已通过业务约束的自定义角色。 */
    public void deleteRole(Long roleId) {
        roleMapper.deleteById(roleId);
    }

    /** 分页查询角色。 */
    public Page<SystemRoleDO> pageRoles(SystemRolePageReqVO req) {
        LambdaQueryWrapper<SystemRoleDO> query = new LambdaQueryWrapper<SystemRoleDO>()
                .eq(req.getEnabled() != null, SystemRoleDO::getEnabled, req.getEnabled())
                .and(req.getKeyword() != null && !req.getKeyword().isBlank(), wrapper -> wrapper
                        .like(SystemRoleDO::getCode, req.getKeyword())
                        .or().like(SystemRoleDO::getName, req.getKeyword()))
                .orderByAsc(SystemRoleDO::getId);
        return roleMapper.selectPage(new Page<>(req.getPageNo(), req.getPageSize()), query);
    }

    /** 查询角色关联用户数。 */
    public long countUsers(Long roleId) {
        return userRoleMapper.countByRoleId(roleId);
    }

    /** 查询角色权限 ID 集合。 */
    public List<Long> findPermissionIds(Long roleId) {
        return rolePermissionMapper.selectPermissionIdsByRoleId(roleId);
    }

    /** 查询权限实体集合。 */
    public List<SystemPermissionDO> findPermissions(List<Long> permissionIds) {
        return permissionMapper.selectByIds(permissionIds);
    }

    /** 查询角色当前完整权限集合，供变更前审计快照使用。 */
    public List<SystemPermissionDO> findPermissionsByRoleId(Long roleId) {
        return findPermissions(findPermissionIds(roleId));
    }

    /** 判断操作者是否拥有指定角色。 */
    public boolean operatorHasRole(Long operatorId, String roleCode) {
        return roleMapper.existsUserRole(operatorId, roleCode);
    }

    /** 原子推进授权版本。 */
    public boolean advanceAuthorizationVersion(Long roleId, Integer expectedVersion) {
        return roleMapper.advanceAuthorizationVersion(roleId, expectedVersion) == 1;
    }

    /** 整体替换角色权限集合。 */
    public void replacePermissions(Long roleId, List<Long> permissionIds) {
        rolePermissionMapper.deleteByRoleId(roleId);
        permissionIds.stream().distinct().forEach(permissionId ->
                rolePermissionMapper.insert(relation(roleId, permissionId)));
    }

    /** 构造单条角色权限关系供集合替换事务批次使用。 */
    private SystemRolePermissionDO relation(Long roleId, Long permissionId) {
        SystemRolePermissionDO relation = new SystemRolePermissionDO();
        relation.setRoleId(roleId);
        relation.setPermissionId(permissionId);
        return relation;
    }
}
