package com.ai.gateway.module.system.user.service;

import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.system.audit.service.SystemAuditService;
import com.ai.gateway.module.system.audit.service.SystemAuditCommand;
import com.ai.gateway.module.system.audit.service.SystemAuditEventTypes;
import com.ai.gateway.module.system.auth.support.SystemAuthSessionManager;
import com.ai.gateway.module.system.auth.support.SystemPasswordService;
import com.ai.gateway.module.system.role.dal.dataobject.SystemRoleDO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserAssignRolesReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserCreateReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserCreateRespVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserUpdateStatusReqVO;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import com.ai.gateway.module.system.user.support.SystemAfterCommitExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 用户管理测试，锁定临时密码、自我保护、超级管理员保底与授权并发规则。
 */
@ExtendWith(MockitoExtension.class)
class SystemUserServiceImplTest {
    /** 用户管理事务仓库。 */
    @Mock
    private SystemUserManagementRepository repository;
    /** 密码服务。 */
    @Mock
    private SystemPasswordService passwordService;
    /** 会话管理器。 */
    @Mock
    private SystemAuthSessionManager sessionManager;
    /** 系统审计服务。 */
    @Mock private SystemAuditService auditService;
    /** 提交后副作用执行器。 */
    @Mock private SystemAfterCommitExecutor afterCommitExecutor;
    /** 被测用户服务。 */
    private SystemUserServiceImpl userService;

    /** 创建三依赖用户服务。 */
    @BeforeEach
    void setUp() {
        userService = new SystemUserServiceImpl(repository, passwordService, sessionManager);
        userService.setAuditService(auditService);
        userService.setAfterCommitExecutor(afterCommitExecutor);
    }

    /**
     * 创建用户应规范化用户名、生成一次性临时密码，并允许空角色集合。
     */
    @Test
    void createUser_shouldReturnTemporaryPasswordAndAllowNoRoles() {
        SystemUserCreateReqVO req = new SystemUserCreateReqVO();
        req.setUsername("  Alice.Admin  ");
        req.setDisplayName("Alice");
        req.setEnabled(true);
        req.setRoleIds(List.of());
        when(passwordService.generateTemporaryPassword()).thenReturn("Temporary-8!");
        when(passwordService.encode("Temporary-8!")).thenReturn("hash");
        when(repository.insertUser(any())).thenAnswer(invocation -> {
            SystemUserDO user = invocation.getArgument(0, SystemUserDO.class);
            user.setId(9L);
            return 9L;
        });

        SystemUserCreateRespVO response = userService.createUser(1L, req);

        assertEquals(9L, response.getId());
        assertEquals("Temporary-8!", response.getTemporaryPassword());
        ArgumentCaptor<SystemUserDO> captor = ArgumentCaptor.forClass(SystemUserDO.class);
        verify(repository).insertUser(captor.capture());
        assertEquals("Alice.Admin", captor.getValue().getUsername());
        assertEquals("alice.admin", captor.getValue().getNormalizedUsername());
        assertEquals("hash", captor.getValue().getPasswordHash());
        assertTrue(captor.getValue().getForcePasswordChange());
        verify(repository).replaceUserRoles(9L, List.of());
    }

    /** 管理员不得通过管理接口禁用自己。 */
    @Test
    void updateStatus_shouldRejectSelfDisable() {
        SystemUserUpdateStatusReqVO req = new SystemUserUpdateStatusReqVO();
        req.setId(7L);
        req.setEnabled(false);

        ServiceException error = assertThrows(ServiceException.class,
                () -> userService.updateStatus(7L, req));

        assertEquals("不能通过管理接口禁用自己", error.getMessage());
        verify(repository, never()).updateUser(any());
    }

    /** 禁用最后一个启用超级管理员必须被保底规则拒绝。 */
    @Test
    void updateStatus_shouldProtectLastEnabledSuperAdmin() {
        SystemUserDO target = user(8L, true, 2);
        when(repository.findUser(8L)).thenReturn(target);
        when(repository.hasRole(8L, "super_admin")).thenReturn(true);
        when(repository.hasRole(7L, "super_admin")).thenReturn(true);
        when(repository.countEnabledUsersWithRole("super_admin")).thenReturn(1L);
        SystemUserUpdateStatusReqVO req = new SystemUserUpdateStatusReqVO();
        req.setId(8L);
        req.setEnabled(false);

        ServiceException error = assertThrows(ServiceException.class,
                () -> userService.updateStatus(7L, req));

        assertEquals("系统必须至少保留一个启用的超级管理员", error.getMessage());
        InOrder order = inOrder(repository);
        order.verify(repository).acquireSuperAdminGuardLock();
        order.verify(repository).countEnabledUsersWithRole("super_admin");
    }

    /** 普通用户管理员即使系统存在多个超级管理员也不能禁用超级管理员。 */
    @Test
    void updateStatus_shouldRequireSuperAdminOperatorForSuperAdminTarget() {
        SystemUserDO target = user(8L, true, 2);
        when(repository.findUser(8L)).thenReturn(target);
        when(repository.hasRole(8L, "super_admin")).thenReturn(true);
        when(repository.hasRole(7L, "super_admin")).thenReturn(false);
        SystemUserUpdateStatusReqVO req = new SystemUserUpdateStatusReqVO();
        req.setId(8L);
        req.setEnabled(false);

        ServiceException error = assertThrows(ServiceException.class,
                () -> userService.updateStatus(7L, req));

        assertEquals(403, error.getCode());
        verify(repository, never()).updateUser(any());
    }

    /** 禁用普通用户应同步发布事件并注销其全部控制台会话。 */
    @Test
    void updateStatus_shouldPublishDisabledEventAndLogoutAllTokens() {
        SystemUserDO target = user(8L, true, 2);
        when(repository.findUser(8L)).thenReturn(target);
        when(repository.hasRole(8L, "super_admin")).thenReturn(false);
        when(repository.publishUserDisabled(8L, 7L)).thenReturn(5L);
        SystemUserUpdateStatusReqVO req = new SystemUserUpdateStatusReqVO();
        req.setId(8L);
        req.setEnabled(false);

        userService.updateStatus(7L, req);

        verify(repository).publishUserDisabled(8L, 7L);
        verify(sessionManager, never()).logoutAllTokens(8L);
        ArgumentCaptor<Runnable> actionCaptor = ArgumentCaptor.forClass(Runnable.class);
        verify(afterCommitExecutor).execute(actionCaptor.capture());
        actionCaptor.getValue().run();
        verify(sessionManager).logoutAllTokens(8L);
        ArgumentCaptor<SystemAuditCommand> auditCaptor = ArgumentCaptor.forClass(SystemAuditCommand.class);
        verify(auditService, times(2)).record(auditCaptor.capture());
        SystemAuditCommand statusAudit = auditCaptor.getAllValues().stream()
                .filter(item -> SystemAuditEventTypes.USER_STATUS_CHANGED.equals(item.getEventType()))
                .findFirst().orElseThrow();
        assertEquals(Map.of("enabled", true), statusAudit.getSummary().get("before"));
        assertEquals(Map.of("enabled", false), statusAudit.getSummary().get("after"));
        assertEquals(5L, statusAudit.getSummary().get("affectedTokenCount"));
    }

    /** 重置密码只在事务提交后注销全部会话。 */
    @Test
    void resetPassword_shouldScheduleLogoutAfterCommit() {
        SystemUserDO target = user(8L, true, 2);
        when(repository.findUser(8L)).thenReturn(target);
        when(passwordService.generateTemporaryPassword()).thenReturn("Temporary-8!");
        when(passwordService.encode("Temporary-8!")).thenReturn("new-hash");

        userService.resetPassword(7L, 8L);

        verify(sessionManager, never()).logoutAllTokens(8L);
        ArgumentCaptor<Runnable> actionCaptor = ArgumentCaptor.forClass(Runnable.class);
        verify(afterCommitExecutor).execute(actionCaptor.capture());
        actionCaptor.getValue().run();
        verify(sessionManager).logoutAllTokens(8L);
    }

    /** 旧授权版本必须整体拒绝，不能先删除一部分关系。 */
    @Test
    void assignRoles_shouldRejectStaleAuthorizationVersion() {
        SystemUserDO target = user(8L, true, 3);
        when(repository.findUser(8L)).thenReturn(target);
        SystemUserAssignRolesReqVO req = rolesReq(8L, 2, List.of(4L));

        ServiceException error = assertThrows(ServiceException.class,
                () -> userService.assignRoles(7L, req));

        assertEquals(409, error.getCode());
        verify(repository, never()).replaceUserRoles(any(), any());
    }

    /** 普通管理员不能分配超级管理员角色。 */
    @Test
    void assignRoles_shouldRejectSuperAdminForNonSuperOperator() {
        SystemUserDO target = user(8L, true, 3);
        when(repository.findUser(8L)).thenReturn(target);
        when(repository.findRoles(List.of(1L))).thenReturn(List.of(role(1L, "super_admin")));
        when(repository.hasRole(8L, "super_admin")).thenReturn(false);
        when(repository.hasRole(7L, "super_admin")).thenReturn(false);
        SystemUserAssignRolesReqVO req = rolesReq(8L, 3, List.of(1L));

        ServiceException error = assertThrows(ServiceException.class,
                () -> userService.assignRoles(7L, req));

        assertEquals(403, error.getCode());
    }

    /** 超级管理员变更要求当前操作者重新输入正确密码。 */
    @Test
    void assignRoles_shouldRequireCurrentPasswordForSuperAdminChange() {
        SystemUserDO target = user(8L, true, 3);
        SystemUserDO operator = user(7L, true, 1);
        when(repository.findUser(8L)).thenReturn(target);
        when(repository.findRoles(List.of(1L))).thenReturn(List.of(role(1L, "super_admin")));
        when(repository.hasRole(8L, "super_admin")).thenReturn(false);
        when(repository.hasRole(7L, "super_admin")).thenReturn(true);
        when(repository.findUser(7L)).thenReturn(operator);
        when(passwordService.matches("wrong", "hash")).thenReturn(false);
        SystemUserAssignRolesReqVO req = rolesReq(8L, 3, List.of(1L));
        req.setCurrentPassword("wrong");

        ServiceException error = assertThrows(ServiceException.class,
                () -> userService.assignRoles(7L, req));

        assertEquals("当前密码错误", error.getMessage());
    }

    /** 角色同步必须在保底锁内替换集合并记录安全前后快照。 */
    @Test
    void assignRoles_shouldRecordBeforeAndAfterRolesUnderGuardLock() {
        SystemUserDO target = user(8L, true, 3);
        SystemRoleDO beforeRole = role(2L, "auditor");
        SystemRoleDO afterRole = role(3L, "config_admin");
        when(repository.findUser(8L)).thenReturn(target);
        when(repository.findRolesByUserId(8L)).thenReturn(List.of(beforeRole));
        when(repository.findRoles(List.of(3L))).thenReturn(List.of(afterRole));
        when(repository.hasRole(8L, "super_admin")).thenReturn(false);
        when(repository.advanceAuthorizationVersion(8L, 3)).thenReturn(true);
        SystemUserAssignRolesReqVO req = rolesReq(8L, 3, List.of(3L));

        userService.assignRoles(7L, req);

        InOrder order = inOrder(repository);
        order.verify(repository).acquireSuperAdminGuardLock();
        order.verify(repository).replaceUserRoles(8L, List.of(3L));
        ArgumentCaptor<SystemAuditCommand> captor = ArgumentCaptor.forClass(SystemAuditCommand.class);
        verify(auditService).record(captor.capture());
        assertEquals(Map.of("roles", List.of("auditor")), captor.getValue().getSummary().get("before"));
        assertEquals(Map.of("roles", List.of("config_admin")), captor.getValue().getSummary().get("after"));
    }

    /** 创建不含二次认证密码的角色集合替换请求。 */
    private SystemUserAssignRolesReqVO rolesReq(Long id, int version, List<Long> roleIds) {
        SystemUserAssignRolesReqVO req = new SystemUserAssignRolesReqVO();
        req.setId(id);
        req.setAuthorizationVersion(version);
        req.setRoleIds(roleIds);
        return req;
    }

    /** 创建测试用户实体。 */
    private SystemUserDO user(Long id, boolean enabled, int version) {
        SystemUserDO user = new SystemUserDO();
        user.setId(id);
        user.setUsername("user" + id);
        user.setNormalizedUsername("user" + id);
        user.setDisplayName("用户" + id);
        user.setPasswordHash("hash");
        user.setEnabled(enabled);
        user.setAuthorizationVersion(version);
        return user;
    }

    /** 创建测试角色实体。 */
    private SystemRoleDO role(Long id, String code) {
        SystemRoleDO role = new SystemRoleDO();
        role.setId(id);
        role.setCode(code);
        role.setNormalizedCode(code);
        role.setEnabled(true);
        return role;
    }
}
