/*
 * 业务定位：控制台真实认证主流程。适用于登录、身份恢复和个人改密；
 * 统一失败响应与实时数据库身份校验必须集中在此，避免各 Controller 分散实现安全规则。
 */
package com.ai.gateway.module.system.auth.service;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.system.audit.service.SystemAuditCommand;
import com.ai.gateway.module.system.audit.service.SystemAuditEventTypes;
import com.ai.gateway.module.system.audit.service.SystemAuditService;
import com.ai.gateway.module.system.audit.service.SystemAuditValues;
import com.ai.gateway.module.system.auth.support.SystemAuthSessionManager;
import com.ai.gateway.module.system.auth.support.SystemLoginSessionPolicy;
import com.ai.gateway.module.system.auth.support.SystemPasswordService;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemAuthLoginReqVO;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemAuthLoginRespVO;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemAuthUserVO;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemChangePasswordReqVO;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 控制台认证实现，统一外部失败信息并明确首次改密与多端会话规则。
 */
@Service
@RequiredArgsConstructor
public class SystemAuthServiceImpl implements SystemAuthService {
    /** 最短密码长度。 */
    private static final int MIN_PASSWORD_LENGTH = 8;
    /** 最长密码长度。 */
    private static final int MAX_PASSWORD_LENGTH = 32;
    /** 对外统一认证失败文案。 */
    private static final String LOGIN_FAILED_MESSAGE = "用户名或密码错误";
    /** 认证身份仓库。 */
    private final SystemAuthUserRepository userRepository;
    /** 密码服务。 */
    private final SystemPasswordService passwordService;
    /** 会话管理器。 */
    private final SystemAuthSessionManager sessionManager;
    /** 系统审计服务，认证失败分类只在该内部边界可见。 */
    private SystemAuditService auditService;

    /** 注入必需系统审计服务。 */
    @org.springframework.beans.factory.annotation.Autowired
    public void setAuditService(SystemAuditService auditService) {
        this.auditService = auditService;
    }

    /**
     * 用户不存在、密码错误或禁用均走相同外部异常，避免泄露账号状态。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SystemAuthLoginRespVO login(SystemAuthLoginReqVO req, String sourceIp) {
        SystemUserDO user = userRepository.findByNormalizedUsername(normalize(req.getUsername()));
        String failureCategory = credentialFailureCategory(user, req.getPassword());
        if (failureCategory != null) {
            auditLoginFailure(req.getUsername(), sourceIp, failureCategory);
            throw exception(GlobalErrorCodeConstants.UNAUTHORIZED, LOGIN_FAILED_MESSAGE);
        }
        updateLastLogin(user, sourceIp);
        SystemLoginSessionPolicy policy = SystemLoginSessionPolicy.consoleDefault();
        String token = sessionManager.login(user.getId(), policy);
        auditLoginSuccess(user, sourceIp);
        return buildIdentity(user, token);
    }

    /** 注销当前客户端，不影响同账号其他设备。 */
    @Override
    public void logout() {
        Long userId = sessionManager.currentUserId();
        SystemUserDO user = userRepository.findById(userId);
        sessionManager.logoutCurrentToken();
        SystemAuditCommand command = auditCommand(SystemAuditEventTypes.LOGOUT, userId,
                SystemAuditValues.TARGET_USER);
        command.setOperatorDisplaySnapshot(user == null ? null : user.getDisplayName());
        command.setTargetId(userId);
        auditService.record(command);
    }

    /** 当前身份始终重新读取数据库用户、角色与权限。 */
    @Override
    public SystemAuthLoginRespVO getCurrentUser(Long userId) {
        SystemUserDO user = requireEnabledUser(userId);
        return buildIdentity(user, null);
    }

    /** 成功改密后仅更新密码摘要并解除首次改密限制，不改变任何现有会话。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long userId, SystemChangePasswordReqVO req) {
        SystemUserDO user = requireEnabledUser(userId);
        if (!passwordService.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "当前密码错误");
        }
        validateNewPassword(user, req.getNewPassword());
        user.setPasswordHash(passwordService.encode(req.getNewPassword()));
        user.setForcePasswordChange(false);
        userRepository.update(user);
        auditPasswordChange(user);
    }

    /** 根据内部身份状态返回安全审计分类，成功时返回 null。 */
    private String credentialFailureCategory(SystemUserDO user, String password) {
        if (user == null) {
            return "USER_NOT_FOUND";
        }
        if (!passwordService.matches(password, user.getPasswordHash())) {
            return "PASSWORD_MISMATCH";
        }
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            return "USER_DISABLED";
        }
        return null;
    }

    /** 校验新密码长度、用户名包含关系及新旧密码差异。 */
    private void validateNewPassword(SystemUserDO user, String password) {
        if (password.length() < MIN_PASSWORD_LENGTH || password.length() > MAX_PASSWORD_LENGTH) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "新密码必须为 8 到 32 个字符");
        }
        if (normalize(password).contains(user.getNormalizedUsername())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "新密码不能包含完整用户名");
        }
        if (passwordService.matches(password, user.getPasswordHash())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "新密码不能与当前密码相同");
        }
    }

    /** 读取当前启用用户，禁用或不存在统一按登录失效处理。 */
    private SystemUserDO requireEnabledUser(Long userId) {
        SystemUserDO user = userRepository.findById(userId);
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())) {
            throw exception(GlobalErrorCodeConstants.UNAUTHORIZED, "登录状态已失效");
        }
        return user;
    }

    /** 保存最近登录时间和来源 IP。 */
    private void updateLastLogin(SystemUserDO user, String sourceIp) {
        user.setLastLoginTime(LocalDateTime.now());
        user.setLastLoginIp(sourceIp);
        userRepository.update(user);
    }

    /** 组装不含密码摘要的身份与实时授权响应。 */
    private SystemAuthLoginRespVO buildIdentity(SystemUserDO user, String token) {
        SystemAuthUserVO userVO = new SystemAuthUserVO();
        userVO.setId(user.getId());
        userVO.setUsername(user.getUsername());
        userVO.setDisplayName(user.getDisplayName());
        SystemAuthLoginRespVO response = new SystemAuthLoginRespVO();
        response.setToken(token);
        response.setUser(userVO);
        response.setRoles(userRepository.getEnabledRoleCodes(user.getId()));
        response.setPermissions(userRepository.getPermissionCodes(user.getId()));
        response.setMustChangePassword(user.getForcePasswordChange());
        return response;
    }

    /** 使用固定区域规则规范化可忽略大小写的身份输入。 */
    private String normalize(String value) {
        return value.strip().toLowerCase(Locale.ROOT);
    }

    /** 以独立事务记录登录失败内部分类，对外仍保持统一文案。 */
    private void auditLoginFailure(String username, String sourceIp, String category) {
        SystemAuditCommand command = auditCommand(SystemAuditEventTypes.LOGIN_FAILED, null,
                SystemAuditValues.TARGET_USER);
        command.setTargetDisplaySnapshot(normalize(username));
        command.setSourceIp(sourceIp);
        command.setResultStatus(SystemAuditValues.RESULT_FAILED);
        command.setSummary(Map.of("failedCategory", category));
        command.setErrorSummary(category);
        auditService.recordIndependent(command);
    }

    /** 记录登录成功及当时的用户展示快照。 */
    private void auditLoginSuccess(SystemUserDO user, String sourceIp) {
        SystemAuditCommand command = auditCommand(SystemAuditEventTypes.LOGIN_SUCCEEDED, user.getId(),
                SystemAuditValues.TARGET_USER);
        command.setOperatorDisplaySnapshot(user.getDisplayName());
        command.setTargetId(user.getId());
        command.setTargetDisplaySnapshot(user.getUsername());
        command.setSourceIp(sourceIp);
        auditService.record(command);
    }

    /** 改密审计只记录用户身份，不保存当前密码、新密码或密码摘要。 */
    private void auditPasswordChange(SystemUserDO user) {
        SystemAuditCommand command = auditCommand(SystemAuditEventTypes.PASSWORD_CHANGED, user.getId(),
                SystemAuditValues.TARGET_USER);
        command.setOperatorDisplaySnapshot(user.getDisplayName());
        command.setTargetId(user.getId());
        command.setTargetDisplaySnapshot(user.getUsername());
        auditService.record(command);
    }

    /** 创建具有统一成功状态的认证审计命令。 */
    private SystemAuditCommand auditCommand(String eventType, Long operatorId, String targetType) {
        SystemAuditCommand command = new SystemAuditCommand();
        command.setEventType(eventType);
        command.setOperatorUserId(operatorId);
        command.setTargetType(targetType);
        command.setResultStatus(SystemAuditValues.RESULT_SUCCESS);
        return command;
    }
}
