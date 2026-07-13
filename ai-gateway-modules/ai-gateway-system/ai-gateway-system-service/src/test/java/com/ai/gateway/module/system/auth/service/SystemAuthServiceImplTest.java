package com.ai.gateway.module.system.auth.service;

import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.system.audit.service.SystemAuditService;
import com.ai.gateway.module.system.auth.support.SystemAuthSessionManager;
import com.ai.gateway.module.system.auth.support.SystemLoginSessionPolicy;
import com.ai.gateway.module.system.auth.support.SystemPasswordService;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemAuthLoginReqVO;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemAuthLoginRespVO;
import com.ai.gateway.module.system.auth.controller.admin.vo.SystemChangePasswordReqVO;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 认证业务测试，锁定真实身份匹配、会话生命周期与首次改密边界。
 */
@ExtendWith(MockitoExtension.class)
class SystemAuthServiceImplTest {
    /** 用户持久化边界。 */
    @Mock
    private SystemAuthUserRepository userRepository;
    /** 密码摘要边界。 */
    @Mock
    private SystemPasswordService passwordService;
    /** 控制台会话边界。 */
    @Mock
    private SystemAuthSessionManager sessionManager;
    /** 系统审计服务。 */
    @Mock
    private SystemAuditService auditService;
    /** 被测认证服务。 */
    private SystemAuthServiceImpl authService;

    /**
     * 每个用例使用同一组可观察协作边界。
     */
    @BeforeEach
    void setUp() {
        authService = new SystemAuthServiceImpl(userRepository, passwordService, sessionManager);
        authService.setAuditService(auditService);
    }

    /**
     * 登录应规范化用户名并创建独立、多端、12 小时且 30 分钟无操作失效的 Token。
     */
    @Test
    void login_shouldUseNormalizedUsernameAndFixedSessionPolicy() {
        SystemUserDO user = user(7L, true, true);
        when(userRepository.findByNormalizedUsername("root.admin")).thenReturn(user);
        when(passwordService.matches("Temporary-8", "hash")).thenReturn(true);
        when(sessionManager.login(org.mockito.ArgumentMatchers.eq(7L), any(SystemLoginSessionPolicy.class)))
                .thenReturn("token-value");
        when(userRepository.getEnabledRoleCodes(7L)).thenReturn(List.of("super_admin"));
        when(userRepository.getPermissionCodes(7L)).thenReturn(List.of("*"));

        SystemAuthLoginRespVO response = authService.login(login("  ROOT.Admin  ", "Temporary-8"), "127.0.0.1");

        assertEquals("token-value", response.getToken());
        assertEquals(List.of("super_admin"), response.getRoles());
        assertEquals(List.of("*"), response.getPermissions());
        assertTrue(response.getMustChangePassword());
        ArgumentCaptor<SystemLoginSessionPolicy> policyCaptor = ArgumentCaptor.forClass(SystemLoginSessionPolicy.class);
        verify(sessionManager).login(org.mockito.ArgumentMatchers.eq(7L), policyCaptor.capture());
        assertEquals(43_200L, policyCaptor.getValue().timeoutSeconds());
        assertEquals(1_800L, policyCaptor.getValue().activeTimeoutSeconds());
        assertTrue(policyCaptor.getValue().concurrent());
        assertFalse(policyCaptor.getValue().shareToken());
        verify(userRepository).update(any(SystemUserDO.class));
    }

    /**
     * 用户不存在、密码错误和禁用必须使用完全相同的外部认证失败响应。
     */
    @Test
    void login_shouldExposeSameUnauthorizedMessageForEveryCredentialFailure() {
        when(userRepository.findByNormalizedUsername("missing")).thenReturn(null);
        ServiceException missing = assertThrows(ServiceException.class,
                () -> authService.login(login("missing", "password"), "127.0.0.1"));

        SystemUserDO disabled = user(8L, false, false);
        when(userRepository.findByNormalizedUsername("disabled")).thenReturn(disabled);
        when(passwordService.matches("password", "hash")).thenReturn(true);
        ServiceException disabledError = assertThrows(ServiceException.class,
                () -> authService.login(login("disabled", "password"), "127.0.0.1"));

        assertEquals(401, missing.getCode());
        assertEquals("用户名或密码错误", missing.getMessage());
        assertEquals(missing.getCode(), disabledError.getCode());
        assertEquals(missing.getMessage(), disabledError.getMessage());
        verify(sessionManager, never()).login(any(), any(SystemLoginSessionPolicy.class));
    }

    /**
     * 改密必须验证旧密码、拒绝相同密码，并在成功后解除首次登录限制。
     */
    @Test
    void changePassword_shouldReplaceHashAndClearRestriction() {
        SystemUserDO user = user(7L, true, true);
        when(userRepository.findById(7L)).thenReturn(user);
        when(passwordService.matches("Temporary-8", "hash")).thenReturn(true);
        when(passwordService.matches("New-password-9", "hash")).thenReturn(false);
        when(passwordService.encode("New-password-9")).thenReturn("new-hash");

        authService.changePassword(7L, changePassword("Temporary-8", "New-password-9"));

        ArgumentCaptor<SystemUserDO> captor = ArgumentCaptor.forClass(SystemUserDO.class);
        verify(userRepository).update(captor.capture());
        assertEquals("new-hash", captor.getValue().getPasswordHash());
        assertFalse(captor.getValue().getForcePasswordChange());
        verifyNoInteractions(sessionManager);
    }

    /**
     * 新密码包含完整用户名时必须拒绝，不允许弱密码通过首次改密入口。
     */
    @Test
    void changePassword_shouldRejectPasswordContainingUsernameIgnoringCase() {
        SystemUserDO user = user(7L, true, true);
        when(userRepository.findById(7L)).thenReturn(user);
        when(passwordService.matches("Temporary-8", "hash")).thenReturn(true);

        ServiceException error = assertThrows(ServiceException.class,
                () -> authService.changePassword(7L, changePassword("Temporary-8", "xxROOT.ADMINyy")));

        assertEquals(400, error.getCode());
        assertEquals("新密码不能包含完整用户名", error.getMessage());
        verify(userRepository, never()).update(any());
    }

    /** 创建登录请求测试夹具。 */
    private SystemAuthLoginReqVO login(String username, String password) {
        SystemAuthLoginReqVO req = new SystemAuthLoginReqVO();
        req.setUsername(username);
        req.setPassword(password);
        return req;
    }

    /** 创建个人改密请求测试夹具。 */
    private SystemChangePasswordReqVO changePassword(String currentPassword, String newPassword) {
        SystemChangePasswordReqVO req = new SystemChangePasswordReqVO();
        req.setCurrentPassword(currentPassword);
        req.setNewPassword(newPassword);
        return req;
    }

    /** 创建认证用户测试夹具。 */
    private SystemUserDO user(Long id, boolean enabled, boolean forcePasswordChange) {
        SystemUserDO user = new SystemUserDO();
        user.setId(id);
        user.setUsername("Root.Admin");
        user.setNormalizedUsername("root.admin");
        user.setDisplayName("系统管理员");
        user.setPasswordHash("hash");
        user.setEnabled(enabled);
        user.setForcePasswordChange(forcePasswordChange);
        return user;
    }
}
