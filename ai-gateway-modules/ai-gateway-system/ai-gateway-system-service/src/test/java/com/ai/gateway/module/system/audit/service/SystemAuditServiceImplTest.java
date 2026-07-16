package com.ai.gateway.module.system.audit.service;

import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditClearReqVO;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditPageReqVO;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditRespVO;
import com.ai.gateway.module.system.audit.dal.dataobject.SystemOperationAuditDO;
import com.ai.gateway.module.system.auth.support.SystemPasswordService;
import com.ai.gateway.module.system.permission.service.SystemAuthorizationQueryService;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

/**
 * 系统审计测试，锁定安全摘要、二次认证和清空后新证据语义。
 */
@ExtendWith(MockitoExtension.class)
class SystemAuditServiceImplTest {
    /** 审计事务仓库。 */
@Mock private SystemAuditRepository repository;
    /** 密码服务。 */
@Mock private SystemPasswordService passwordService;
    /** 实时角色查询。 */
@Mock private SystemAuthorizationQueryService authorizationQueryService;
    /** 被测审计服务。 */
    private SystemAuditServiceImpl auditService;

    /** 创建三依赖审计服务。 */
    @BeforeEach
    void setUp() {
        auditService = new SystemAuditServiceImpl(repository, passwordService, authorizationQueryService);
    }

    /** 安全摘要必须丢弃密码、Token、摘要及外部凭据字段。 */
    @Test
    void record_shouldPersistOnlyWhitelistedSummaryFields() {
        SystemAuditCommand command = new SystemAuditCommand();
        command.setEventType(SystemAuditEventTypes.USER_CREATED);
        command.setOperatorUserId(7L);
        command.setTargetType("USER");
        command.setTargetId(8L);
        command.setResultStatus("SUCCESS");
        command.setSummary(Map.of(
                "displayName", "Alice",
                "roles", List.of("auditor"),
                "before", Map.of("enabled", true, "passwordHash", "hidden-hash"),
                "temporaryPassword", "Secret-8!",
                "tokenHash", "hash-value"));

        auditService.record(command);

        ArgumentCaptor<SystemOperationAuditDO> captor = ArgumentCaptor.forClass(SystemOperationAuditDO.class);
        verify(repository).insert(captor.capture());
        String summary = captor.getValue().getChangeSummary();
        assertEquals("{\"displayName\":\"Alice\",\"roles\":[\"auditor\"],\"before\":{\"enabled\":true}}", summary);
        assertFalse(summary.contains("Secret-8!"));
        assertFalse(summary.contains("hash-value"));
        assertFalse(summary.contains("hidden-hash"));
    }

    /** 角色资料前后态中的职责描述属于安全字段，必须完整进入审计证据。 */
    @Test
    void record_shouldPersistRoleDescriptionInBeforeAndAfterState() {
        SystemAuditCommand command = new SystemAuditCommand();
        command.setEventType(SystemAuditEventTypes.ROLE_UPDATED);
        command.setResultStatus("SUCCESS");
        command.setSummary(Map.of(
                "before", Map.of("displayName", "旧角色", "description", "旧描述"),
                "after", Map.of("displayName", "新角色", "description", "新描述")));

        auditService.record(command);

        ArgumentCaptor<SystemOperationAuditDO> captor = ArgumentCaptor.forClass(SystemOperationAuditDO.class);
        verify(repository).insert(captor.capture());
        assertEquals("{\"before\":{\"displayName\":\"旧角色\",\"description\":\"旧描述\"},"
                        + "\"after\":{\"displayName\":\"新角色\",\"description\":\"新描述\"}}",
                captor.getValue().getChangeSummary());
    }

    /** 分页响应必须由唯一事件目录补充中文名称。 */
    @Test
    void page_shouldReturnCatalogEventName() {
        SystemOperationAuditDO audit = new SystemOperationAuditDO();
        audit.setId(9L);
        audit.setEventType(SystemAuditEventTypes.PASSWORD_CHANGED);
        Page<SystemOperationAuditDO> page = new Page<>(1, 20);
        page.setRecords(List.of(audit));
        page.setTotal(1);
        when(repository.page(any())).thenReturn(page);

        SystemAuditRespVO response = auditService.page(new SystemAuditPageReqVO()).getList().get(0);

        assertEquals("修改密码", response.getEventName());
    }

    /** 未登记事件必须在写入仓库前被拒绝。 */
    @Test
    void record_shouldRejectUnregisteredEventBeforeInsert() {
        SystemAuditCommand command = new SystemAuditCommand();
        command.setEventType("UNKNOWN_EVENT");

        assertThrows(IllegalStateException.class, () -> auditService.record(command));
        verify(repository, never()).insert(any());
    }

    /** 清空审计必须验证超级管理员当前密码。 */
    @Test
    void clear_shouldRejectWrongCurrentPassword() {
        SystemUserDO operator = operator();
        when(repository.findUser(7L)).thenReturn(operator);
        when(authorizationQueryService.getEnabledRoleCodes(7L)).thenReturn(List.of("super_admin"));
        when(passwordService.matches("wrong", "hash")).thenReturn(false);
        SystemAuditClearReqVO req = new SystemAuditClearReqVO();
        req.setCurrentPassword("wrong");

        ServiceException error = assertThrows(ServiceException.class,
                () -> auditService.clear(7L, "127.0.0.1", req));

        assertEquals("当前密码错误", error.getMessage());
    }

    /** 清空后只保留新的清空事件并记录被清除数量。 */
    @Test
    void clear_shouldDeleteOldRowsThenInsertClearEvidence() {
        SystemUserDO operator = operator();
        when(repository.findUser(7L)).thenReturn(operator);
        when(authorizationQueryService.getEnabledRoleCodes(7L)).thenReturn(List.of("super_admin"));
        when(passwordService.matches("Correct-8", "hash")).thenReturn(true);
        when(repository.deleteAll()).thenReturn(12);
        SystemAuditClearReqVO req = new SystemAuditClearReqVO();
        req.setCurrentPassword("Correct-8");

        auditService.clear(7L, "127.0.0.1", req);

        ArgumentCaptor<SystemOperationAuditDO> captor = ArgumentCaptor.forClass(SystemOperationAuditDO.class);
        verify(repository).insert(captor.capture());
        assertEquals(SystemAuditEventTypes.AUDIT_CLEARED, captor.getValue().getEventType());
        assertEquals("{\"clearedCount\":12}", captor.getValue().getChangeSummary());
    }

    /** 创建执行清空操作的超级管理员测试夹具。 */
    private SystemUserDO operator() {
        SystemUserDO user = new SystemUserDO();
        user.setId(7L);
        user.setDisplayName("系统管理员");
        user.setPasswordHash("hash");
        return user;
    }
}
