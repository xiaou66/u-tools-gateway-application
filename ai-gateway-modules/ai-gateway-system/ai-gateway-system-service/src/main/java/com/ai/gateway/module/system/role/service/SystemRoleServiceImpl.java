/*
 * 业务定位：自定义角色生命周期和权限集合管理。适用于后台授权配置；
 * 内置角色保护、权限子集与乐观锁在此集中执行，确保授权变化可解释且不覆盖并发修改。
 */
package com.ai.gateway.module.system.role.service;

import com.ai.gateway.framework.common.exception.ErrorCode;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.system.audit.service.SystemAuditCommand;
import com.ai.gateway.module.system.audit.service.SystemAuditEventTypes;
import com.ai.gateway.module.system.audit.service.SystemAuditService;
import com.ai.gateway.module.system.audit.service.SystemAuditValues;
import com.ai.gateway.module.system.permission.dal.dataobject.SystemPermissionDO;
import com.ai.gateway.module.system.permission.service.SystemAuthorizationQueryService;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleCreateReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRolePageReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleRespVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleSyncPermissionsReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleUpdateReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleUpdateStatusReqVO;
import com.ai.gateway.module.system.role.dal.dataobject.SystemRoleDO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 角色管理实现，内置角色不可变，自定义授权受操作者权限子集约束。
 */
@Service
@RequiredArgsConstructor
public class SystemRoleServiceImpl implements SystemRoleService {
    /** 超级管理员角色编码。 */
    private static final String SUPER_ADMIN = "super_admin";
    /** 授权并发冲突码。 */
    private static final ErrorCode AUTHORIZATION_CONFLICT =
            new ErrorCode(409, "授权已被其他管理员修改，请刷新后重试");
    /** 角色事务仓库。 */
    private final SystemRoleManagementRepository repository;
    /** 操作者实时权限查询。 */
    private final SystemAuthorizationQueryService authorizationQueryService;
    /** 系统审计服务。 */
    private SystemAuditService auditService;

    /** 注入必需系统审计服务。 */
    @org.springframework.beans.factory.annotation.Autowired
    public void setAuditService(SystemAuditService auditService) {
        this.auditService = auditService;
    }

    /** 分页查询并回填用户数和权限数。 */
    @Override
    public PageResult<SystemRoleRespVO> pageRoles(SystemRolePageReqVO req) {
        Page<SystemRoleDO> page = repository.pageRoles(req);
        return new PageResult<>(page.getRecords().stream().map(this::toResponse).toList(), page.getTotal());
    }

    /** 查询角色详情。 */
    @Override
    public SystemRoleRespVO getRole(Long id) {
        return toResponse(requireRole(id));
    }

    /** 创建规范化编码唯一的自定义角色。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createRole(Long operatorId, SystemRoleCreateReqVO req) {
        String code = req.getCode().strip();
        String normalizedCode = code.toLowerCase(Locale.ROOT);
        if (repository.findByNormalizedCode(normalizedCode) != null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "角色编码已存在");
        }
        SystemRoleDO role = new SystemRoleDO();
        role.setCode(code);
        role.setNormalizedCode(normalizedCode);
        role.setName(req.getName());
        role.setDescription(req.getDescription());
        role.setEnabled(req.getEnabled());
        role.setBuiltIn(false);
        role.setAuthorizationVersion(0);
        role.setCreatorId(operatorId);
        role.setUpdaterId(operatorId);
        Long roleId = repository.insertRole(role);
        role.setId(roleId);
        recordRoleChange(SystemAuditEventTypes.ROLE_CREATED, operatorId,
                new RoleAuditTarget(role, Map.of("displayName", role.getName(), "enabled", role.getEnabled())));
        return roleId;
    }

    /** 更新自定义角色展示资料，不提供编码修改。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRole(Long operatorId, SystemRoleUpdateReqVO req) {
        SystemRoleDO role = requireCustomRole(req.getId());
        Map<String, Object> before = profileState(role.getName(), role.getDescription());
        role.setName(req.getName());
        role.setDescription(req.getDescription());
        role.setUpdaterId(operatorId);
        repository.updateRole(role);
        recordRoleChange(SystemAuditEventTypes.ROLE_UPDATED, operatorId,
                new RoleAuditTarget(role, Map.of(
                        "before", before,
                        "after", profileState(role.getName(), role.getDescription()))));
    }

    /** 内置角色状态固定，不允许通过管理接口停用。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long operatorId, SystemRoleUpdateStatusReqVO req) {
        SystemRoleDO role = requireCustomRole(req.getId());
        boolean beforeEnabled = role.getEnabled();
        role.setEnabled(req.getEnabled());
        role.setUpdaterId(operatorId);
        repository.updateRole(role);
        recordRoleChange(SystemAuditEventTypes.ROLE_STATUS_CHANGED, operatorId,
                new RoleAuditTarget(role, Map.of(
                        "before", Map.of("enabled", beforeEnabled),
                        "after", Map.of("enabled", role.getEnabled()))));
    }

    /** 仅删除已禁用且无关联用户的自定义角色。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRole(Long operatorId, Long id) {
        SystemRoleDO role = requireCustomRole(id);
        if (Boolean.TRUE.equals(role.getEnabled())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "只能删除已禁用的角色");
        }
        if (repository.countUsers(id) > 0) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "存在关联用户的角色不能删除");
        }
        repository.deleteRole(id);
        recordRoleChange(SystemAuditEventTypes.ROLE_DELETED, operatorId,
                new RoleAuditTarget(role, Map.of()));
    }

    /** 验证权限目录、可授予子集并以版本抢占保证集合原子替换。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncPermissions(Long operatorId, SystemRoleSyncPermissionsReqVO req) {
        SystemRoleDO role = requireCustomRole(req.getId());
        if (!role.getAuthorizationVersion().equals(req.getAuthorizationVersion())) {
            throw exception(AUTHORIZATION_CONFLICT);
        }
        List<SystemPermissionDO> beforePermissions = repository.findPermissionsByRoleId(req.getId());
        List<SystemPermissionDO> permissions = validatePermissions(req.getPermissionIds());
        validateGrantSubset(operatorId, permissions);
        if (!repository.advanceAuthorizationVersion(req.getId(), req.getAuthorizationVersion())) {
            throw exception(AUTHORIZATION_CONFLICT);
        }
        repository.replacePermissions(req.getId(), req.getPermissionIds());
        recordRoleChange(SystemAuditEventTypes.ROLE_PERMISSIONS_CHANGED, operatorId,
                new RoleAuditTarget(role, Map.of(
                        "before", Map.of("permissions", permissionCodes(beforePermissions)),
                        "after", Map.of("permissions", permissionCodes(permissions)))));
    }

    /** 非超级管理员只能授予其当前实时拥有的权限子集。 */
    private void validateGrantSubset(Long operatorId, List<SystemPermissionDO> permissions) {
        if (repository.operatorHasRole(operatorId, SUPER_ADMIN)) {
            return;
        }
        Set<String> operatorPermissions = new HashSet<>(authorizationQueryService.getPermissionCodes(operatorId));
        boolean outsideSubset = permissions.stream()
                .map(SystemPermissionDO::getCode)
                .anyMatch(code -> !operatorPermissions.contains(code));
        if (outsideSubset) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN, "不能授予自己未拥有的权限");
        }
    }

    /** 验证权限 ID 集合全部属于固定只读目录。 */
    private List<SystemPermissionDO> validatePermissions(List<Long> permissionIds) {
        List<Long> distinctIds = permissionIds.stream().distinct().toList();
        List<SystemPermissionDO> permissions = repository.findPermissions(distinctIds);
        if (permissions.size() != distinctIds.size()) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "权限不存在");
        }
        return permissions;
    }

    /** 读取可管理的自定义角色，内置角色拒绝所有在线修改。 */
    private SystemRoleDO requireCustomRole(Long id) {
        SystemRoleDO role = requireRole(id);
        if (Boolean.TRUE.equals(role.getBuiltIn())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "内置角色不能删除");
        }
        return role;
    }

    /** 读取必需角色，不对不存在目标静默处理。 */
    private SystemRoleDO requireRole(Long id) {
        SystemRoleDO role = repository.findRole(id);
        if (role == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "角色不存在");
        }
        return role;
    }

    /** 转换角色详情并回填关联用户数、权限数和授权版本。 */
    private SystemRoleRespVO toResponse(SystemRoleDO role) {
        List<Long> permissionIds = repository.findPermissionIds(role.getId());
        SystemRoleRespVO response = new SystemRoleRespVO();
        response.setId(role.getId());
        response.setCode(role.getCode());
        response.setName(role.getName());
        response.setDescription(role.getDescription());
        response.setEnabled(role.getEnabled());
        response.setBuiltIn(role.getBuiltIn());
        response.setAuthorizationVersion(role.getAuthorizationVersion());
        response.setPermissionIds(permissionIds);
        response.setPermissionCount(permissionIds.size());
        response.setUserCount(repository.countUsers(role.getId()));
        return response;
    }

    /** 记录角色变更安全摘要，写入失败参与当前业务事务回滚。 */
    private void recordRoleChange(String eventType, Long operatorId, RoleAuditTarget target) {
        SystemAuditCommand command = new SystemAuditCommand();
        command.setEventType(eventType);
        command.setOperatorUserId(operatorId);
        command.setTargetType(SystemAuditValues.TARGET_ROLE);
        command.setTargetId(target.role().getId());
        command.setTargetDisplaySnapshot(target.role().getCode());
        command.setResultStatus(SystemAuditValues.RESULT_SUCCESS);
        command.setSummary(target.summary());
        auditService.record(command);
    }

    /** 构造允许空描述的角色资料审计状态，避免可选字段导致审计中断。 */
    private Map<String, Object> profileState(String displayName, String description) {
        Map<String, Object> state = new java.util.LinkedHashMap<>();
        state.put("displayName", displayName);
        state.put("description", description);
        return state;
    }

    /** 提取稳定权限码供角色权限变更前后快照使用。 */
    private List<String> permissionCodes(List<SystemPermissionDO> permissions) {
        return permissions.stream().map(SystemPermissionDO::getCode).toList();
    }

    /** 角色审计目标及其结构化安全摘要。 */
    private record RoleAuditTarget(SystemRoleDO role, Map<String, Object> summary) {
    }
}
