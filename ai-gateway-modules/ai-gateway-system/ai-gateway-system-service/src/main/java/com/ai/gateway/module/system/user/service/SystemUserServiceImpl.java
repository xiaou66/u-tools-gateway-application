/*
 * 业务定位：系统用户生命周期与角色集合管理。适用于后台账号维护；
 * 自我限制、超级管理员保底和授权乐观锁必须在此统一执行，不能依赖前端隐藏操作。
 */
package com.ai.gateway.module.system.user.service;

import com.ai.gateway.framework.common.exception.ErrorCode;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.system.audit.service.SystemAuditCommand;
import com.ai.gateway.module.system.audit.service.SystemAuditEventTypes;
import com.ai.gateway.module.system.audit.service.SystemAuditService;
import com.ai.gateway.module.system.audit.service.SystemAuditValues;
import com.ai.gateway.module.system.auth.support.SystemAuthSessionManager;
import com.ai.gateway.module.system.auth.support.SystemPasswordService;
import com.ai.gateway.module.system.role.dal.dataobject.SystemRoleDO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserAssignRolesReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserCreateReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserCreateRespVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserOptionPageReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserOptionRespVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserPageReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserRespVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserUpdateReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserUpdateStatusReqVO;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import com.ai.gateway.module.system.user.support.SystemAfterCommitExecutor;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 用户管理实现，执行不可删除、自我限制、超级管理员保底和乐观锁规则。
 */
@Service
@RequiredArgsConstructor
public class SystemUserServiceImpl implements SystemUserService {
    /** 超级管理员角色编码。 */
    private static final String SUPER_ADMIN = "super_admin";
    /** 授权冲突业务码。 */
    private static final ErrorCode AUTHORIZATION_CONFLICT =
            new ErrorCode(409, "授权已被其他管理员修改，请刷新后重试");
    /** 用户事务仓库。 */
    private final SystemUserManagementRepository repository;
    /** 密码服务。 */
    private final SystemPasswordService passwordService;
    /** 会话管理器。 */
    private final SystemAuthSessionManager sessionManager;
    /** 系统审计服务。 */
    private SystemAuditService auditService;
    /** 数据库提交后副作用执行器。 */
    private SystemAfterCommitExecutor afterCommitExecutor;

    /** 注入必需系统审计服务。 */
    @org.springframework.beans.factory.annotation.Autowired
    public void setAuditService(SystemAuditService auditService) {
        this.auditService = auditService;
    }

    /** 注入必需的提交后副作用执行器。 */
    @org.springframework.beans.factory.annotation.Autowired
    public void setAfterCommitExecutor(SystemAfterCommitExecutor afterCommitExecutor) {
        this.afterCommitExecutor = afterCommitExecutor;
    }

    /** 查询用户分页并回填角色集合。 */
    @Override
    public PageResult<SystemUserRespVO> pageUsers(SystemUserPageReqVO req) {
        Page<SystemUserDO> page = repository.pageUsers(req);
        return new PageResult<>(page.getRecords().stream().map(this::toResponse).toList(), page.getTotal());
    }

    /** 分页读取不包含管理字段和角色查询的用户选项。 */
    @Override
    public PageResult<SystemUserOptionRespVO> pageUserOptions(SystemUserOptionPageReqVO req) {
        Page<SystemUserDO> page = repository.pageUserOptions(req);
        return new PageResult<>(page.getRecords().stream().map(this::toOptionResponse).toList(), page.getTotal());
    }

    /** 查询用户详情，不返回密码摘要。 */
    @Override
    public SystemUserRespVO getUser(Long id) {
        return toResponse(requireUser(id));
    }

    /** 创建用户并仅在当前响应返回临时密码。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SystemUserCreateRespVO createUser(Long operatorId, SystemUserCreateReqVO req) {
        String username = req.getUsername().strip();
        String normalized = normalize(username);
        if (repository.findByNormalizedUsername(normalized) != null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "用户名已存在");
        }
        List<SystemRoleDO> roles = validateRolesExist(req.getRoleIds());
        validateSuperAdminGrant(operatorId, req.getCurrentPassword(), roles);
        String temporaryPassword = passwordService.generateTemporaryPassword();
        SystemUserDO user = newUser(req, temporaryPassword, operatorId);
        Long userId = repository.insertUser(user);
        repository.replaceUserRoles(userId, req.getRoleIds());
        recordUserChange(SystemAuditEventTypes.USER_CREATED, operatorId,
                new UserAuditTarget(user, Map.of("displayName", user.getDisplayName(),
                        "enabled", user.getEnabled(), "roles", roleCodes(roles))));
        return temporaryPasswordResponse(userId, temporaryPassword);
    }

    /** 用户名不可修改，资料入口只更新展示名称。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUser(Long operatorId, SystemUserUpdateReqVO req) {
        SystemUserDO user = requireUser(req.getId());
        String beforeDisplayName = user.getDisplayName();
        user.setDisplayName(req.getDisplayName());
        user.setUpdaterId(operatorId);
        repository.updateUser(user);
        recordUserChange(SystemAuditEventTypes.USER_UPDATED, operatorId,
                new UserAuditTarget(user, Map.of(
                        "before", Map.of("displayName", beforeDisplayName),
                        "after", Map.of("displayName", user.getDisplayName()))));
    }

    /**
     * 禁用同步发布跨模块事件，任何监听失败都会回滚数据库事务。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long operatorId, SystemUserUpdateStatusReqVO req) {
        if (operatorId.equals(req.getId()) && !req.getEnabled()) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "不能通过管理接口禁用自己");
        }
        if (!req.getEnabled()) {
            repository.acquireSuperAdminGuardLock();
        }
        SystemUserDO user = requireUser(req.getId());
        boolean beforeEnabled = user.getEnabled();
        validateSuperAdminStatusOperator(operatorId, user, req.getEnabled());
        protectLastSuperAdmin(user, req.getEnabled());
        user.setEnabled(req.getEnabled());
        user.setUpdaterId(operatorId);
        repository.updateUser(user);
        if (!req.getEnabled()) {
            long affectedTokenCount = repository.publishUserDisabled(req.getId(), operatorId);
            recordUserChange(SystemAuditEventTypes.USER_STATUS_CHANGED, operatorId,
                    new UserAuditTarget(user, statusSummary(beforeEnabled, user.getEnabled(), affectedTokenCount)));
            scheduleForcedLogout(new ForcedLogoutTarget(req.getId(), operatorId, user.getUsername()));
            return;
        }
        recordUserChange(SystemAuditEventTypes.USER_STATUS_CHANGED, operatorId,
                new UserAuditTarget(user, statusSummary(beforeEnabled, user.getEnabled(), null)));
    }

    /** 重置密码不发布禁用事件，不影响 MCP Token，只注销控制台会话。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SystemUserCreateRespVO resetPassword(Long operatorId, Long targetId) {
        if (operatorId.equals(targetId)) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "不能通过管理接口重置自己的密码");
        }
        SystemUserDO user = requireUser(targetId);
        String temporaryPassword = passwordService.generateTemporaryPassword();
        user.setPasswordHash(passwordService.encode(temporaryPassword));
        user.setForcePasswordChange(true);
        user.setUpdaterId(operatorId);
        repository.updateUser(user);
        scheduleForcedLogout(new ForcedLogoutTarget(targetId, operatorId, user.getUsername()));
        recordUserChange(SystemAuditEventTypes.USER_PASSWORD_RESET, operatorId,
                new UserAuditTarget(user, Map.of()));
        return temporaryPasswordResponse(targetId, temporaryPassword);
    }

    /** 集合替换前完成自我限制、角色合法性、高风险验证与版本抢占。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignRoles(Long operatorId, SystemUserAssignRolesReqVO req) {
        if (operatorId.equals(req.getId())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "不能通过管理接口修改自己的角色");
        }
        repository.acquireSuperAdminGuardLock();
        SystemUserDO target = requireUser(req.getId());
        validateExpectedVersion(target, req.getAuthorizationVersion());
        List<SystemRoleDO> beforeRoles = repository.findRolesByUserId(req.getId());
        List<SystemRoleDO> roles = validateRolesExist(req.getRoleIds());
        boolean targetSuperAdmin = roles.stream().anyMatch(this::isSuperAdmin);
        SuperAdminChange superAdminChange = new SuperAdminChange(
                target, repository.hasRole(target.getId(), SUPER_ADMIN), targetSuperAdmin);
        validateSuperAdminChange(operatorId, req, superAdminChange);
        if (!repository.advanceAuthorizationVersion(req.getId(), req.getAuthorizationVersion())) {
            throw exception(AUTHORIZATION_CONFLICT);
        }
        repository.replaceUserRoles(req.getId(), req.getRoleIds());
        UserAuditTarget auditTarget = new UserAuditTarget(target, Map.of(
                "before", Map.of("roles", roleCodes(beforeRoles)),
                "after", Map.of("roles", roleCodes(roles))));
        recordUserChange(SystemAuditEventTypes.USER_ROLES_CHANGED, operatorId, auditTarget);
        if (superAdminChange.changed()) {
            recordUserChange(SystemAuditEventTypes.SUPER_ADMIN_CHANGED, operatorId, auditTarget);
        }
    }

    /** 校验超级管理员角色变化的操作者身份、二次密码及最后管理员保底。 */
    private void validateSuperAdminChange(Long operatorId, SystemUserAssignRolesReqVO req,
                                          SuperAdminChange change) {
        if (!change.changed()) {
            return;
        }
        if (!repository.hasRole(operatorId, SUPER_ADMIN)) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN, "只有超级管理员可以变更超级管理员角色");
        }
        validateOperatorPassword(operatorId, req.getCurrentPassword());
        if (change.currentSuperAdmin() && change.target().getEnabled()
                && repository.countEnabledUsersWithRole(SUPER_ADMIN) <= 1) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "系统必须至少保留一个启用的超级管理员");
        }
    }

    /** 重新验证当前操作者密码，高风险操作不得复用前端已有状态。 */
    private void validateOperatorPassword(Long operatorId, String password) {
        SystemUserDO operator = requireUser(operatorId);
        if (password == null || !passwordService.matches(password, operator.getPasswordHash())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "当前密码错误");
        }
    }

    /** 创建用户时若直接授予超级管理员，执行同等二次认证规则。 */
    private void validateSuperAdminGrant(Long operatorId, String password, List<SystemRoleDO> roles) {
        if (roles.stream().noneMatch(this::isSuperAdmin)) {
            return;
        }
        if (!repository.hasRole(operatorId, SUPER_ADMIN)) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN, "只有超级管理员可以授予超级管理员角色");
        }
        validateOperatorPassword(operatorId, password);
    }

    /** 禁用超级管理员只能由另一名超级管理员执行。 */
    private void validateSuperAdminStatusOperator(Long operatorId, SystemUserDO target, boolean enabled) {
        if (enabled || !repository.hasRole(target.getId(), SUPER_ADMIN)) {
            return;
        }
        if (!repository.hasRole(operatorId, SUPER_ADMIN)) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN, "只有超级管理员可以禁用超级管理员");
        }
    }

    /** 禁止禁用系统最后一个启用的超级管理员。 */
    private void protectLastSuperAdmin(SystemUserDO user, boolean enabled) {
        if (enabled || !user.getEnabled() || !repository.hasRole(user.getId(), SUPER_ADMIN)) {
            return;
        }
        if (repository.countEnabledUsersWithRole(SUPER_ADMIN) <= 1) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "系统必须至少保留一个启用的超级管理员");
        }
    }

    /** 验证角色 ID 集合全部存在并返回实体供高风险判断和审计使用。 */
    private List<SystemRoleDO> validateRolesExist(List<Long> roleIds) {
        List<Long> distinctIds = roleIds.stream().distinct().toList();
        List<SystemRoleDO> roles = repository.findRoles(distinctIds);
        if (roles.size() != distinctIds.size()) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "角色不存在");
        }
        return roles;
    }

    /** 在执行任何关系写入前拒绝客户端旧授权版本。 */
    private void validateExpectedVersion(SystemUserDO user, Integer version) {
        if (!user.getAuthorizationVersion().equals(version)) {
            throw exception(AUTHORIZATION_CONFLICT);
        }
    }

    /** 读取必需用户，管理接口不对不存在目标静默处理。 */
    private SystemUserDO requireUser(Long id) {
        SystemUserDO user = repository.findUser(id);
        if (user == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "用户不存在");
        }
        return user;
    }

    /** 构造强制首次改密的新用户实体，明文临时密码只用于本次摘要计算。 */
    private SystemUserDO newUser(SystemUserCreateReqVO req, String temporaryPassword, Long operatorId) {
        SystemUserDO user = new SystemUserDO();
        String username = req.getUsername().strip();
        user.setUsername(username);
        user.setNormalizedUsername(normalize(username));
        user.setDisplayName(req.getDisplayName());
        user.setPasswordHash(passwordService.encode(temporaryPassword));
        user.setEnabled(req.getEnabled());
        user.setForcePasswordChange(true);
        user.setAuthorizationVersion(0);
        user.setCreatorId(operatorId);
        user.setUpdaterId(operatorId);
        return user;
    }

    /** 构造只展示一次的临时密码响应。 */
    private SystemUserCreateRespVO temporaryPasswordResponse(Long id, String password) {
        SystemUserCreateRespVO response = new SystemUserCreateRespVO();
        response.setId(id);
        response.setTemporaryPassword(password);
        return response;
    }

    /** 转换不包含密码摘要的用户响应并回填角色版本集合。 */
    private SystemUserRespVO toResponse(SystemUserDO user) {
        SystemUserRespVO response = new SystemUserRespVO();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setDisplayName(user.getDisplayName());
        response.setEnabled(user.getEnabled());
        response.setMustChangePassword(user.getForcePasswordChange());
        response.setAuthorizationVersion(user.getAuthorizationVersion());
        response.setRoleIds(repository.findRoleIds(user.getId()));
        response.setLastLoginTime(user.getLastLoginTime());
        response.setCreateTime(user.getCreateTime());
        return response;
    }

    /** 转换不包含管理字段的用户选项。 */
    private SystemUserOptionRespVO toOptionResponse(SystemUserDO user) {
        SystemUserOptionRespVO response = new SystemUserOptionRespVO();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setDisplayName(user.getDisplayName());
        return response;
    }

    /** 判断角色是否为不可由普通管理员操作的超级管理员角色。 */
    private boolean isSuperAdmin(SystemRoleDO role) {
        return SUPER_ADMIN.equals(role.getNormalizedCode());
    }

    /** 使用固定区域规则生成大小写无关唯一键。 */
    private String normalize(String value) {
        return value.toLowerCase(Locale.ROOT);
    }

    /** 记录用户变更的安全摘要，写入失败由事务向上抛出。 */
    private void recordUserChange(String eventType, Long operatorId, UserAuditTarget target) {
        SystemAuditCommand command = new SystemAuditCommand();
        command.setEventType(eventType);
        command.setOperatorUserId(operatorId);
        command.setTargetType(SystemAuditValues.TARGET_USER);
        command.setTargetId(target.user().getId());
        command.setTargetDisplaySnapshot(target.user().getUsername());
        command.setResultStatus(SystemAuditValues.RESULT_SUCCESS);
        command.setSummary(target.summary());
        auditService.record(command);
    }

    /** 注册提交后强制下线，避免主事务回滚时提前失效已登录会话。 */
    private void scheduleForcedLogout(ForcedLogoutTarget target) {
        afterCommitExecutor.execute(() -> executeForcedLogout(target));
    }

    /** 注销成功或失败后以独立事务落审计，失败必须保留原始异常语义。 */
    private void executeForcedLogout(ForcedLogoutTarget target) {
        try {
            sessionManager.logoutAllTokens(target.userId());
        } catch (RuntimeException logoutError) {
            recordForcedLogoutFailure(target, logoutError);
            throw logoutError;
        }
        auditService.recordIndependent(forcedLogoutCommand(target, SystemAuditValues.RESULT_SUCCESS, null));
    }

    /** 失败审计自身异常作为 suppressed 保留，不能覆盖会话注销的根因。 */
    private void recordForcedLogoutFailure(ForcedLogoutTarget target, RuntimeException logoutError) {
        try {
            auditService.recordIndependent(forcedLogoutCommand(
                    target, SystemAuditValues.RESULT_FAILED, "SESSION_LOGOUT_FAILED"));
        } catch (RuntimeException auditError) {
            logoutError.addSuppressed(auditError);
        }
    }

    /** 构造不包含凭据与底层异常信息的强制下线审计命令。 */
    private SystemAuditCommand forcedLogoutCommand(ForcedLogoutTarget target, String resultStatus,
                                                    String errorSummary) {
        SystemAuditCommand command = new SystemAuditCommand();
        command.setEventType(SystemAuditEventTypes.FORCED_LOGOUT);
        command.setOperatorUserId(target.operatorId());
        command.setTargetType(SystemAuditValues.TARGET_USER);
        command.setTargetId(target.userId());
        command.setTargetDisplaySnapshot(target.username());
        command.setResultStatus(resultStatus);
        command.setSummary(Map.of());
        command.setErrorSummary(errorSummary);
        return command;
    }

    /** 提取稳定角色编码供审计解释授权来源。 */
    private List<String> roleCodes(List<SystemRoleDO> roles) {
        return roles.stream().map(SystemRoleDO::getCode).toList();
    }

    /** 构造用户状态变更的安全前后快照和 MCP Token 影响数量。 */
    private Map<String, Object> statusSummary(boolean before, boolean after, Long affectedTokenCount) {
        Map<String, Object> summary = new java.util.LinkedHashMap<>();
        summary.put("before", Map.of("enabled", before));
        summary.put("after", Map.of("enabled", after));
        if (affectedTokenCount != null) {
            summary.put("affectedTokenCount", affectedTokenCount);
        }
        return summary;
    }

    /** 用户审计目标及结构化安全摘要。 */
    private record UserAuditTarget(SystemUserDO user, Map<String, Object> summary) {
    }

    /** 提交后强制下线所需的稳定目标快照。 */
    private record ForcedLogoutTarget(Long userId, Long operatorId, String username) {
    }

    /** 超级管理员角色变化上下文，避免高风险校验依赖松散布尔参数。 */
    private record SuperAdminChange(SystemUserDO target, boolean currentSuperAdmin, boolean targetSuperAdmin) {
        /** 是否发生超级管理员角色变化。 */
        private boolean changed() {
            return currentSuperAdmin != targetSuperAdmin;
        }
    }
}
