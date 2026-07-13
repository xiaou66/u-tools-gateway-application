package com.ai.gateway.module.system.role.service;

import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.system.audit.service.SystemAuditService;
import com.ai.gateway.module.system.audit.service.SystemAuditCommand;
import com.ai.gateway.module.system.permission.dal.dataobject.SystemPermissionDO;
import com.ai.gateway.module.system.permission.service.SystemAuthorizationQueryService;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleCreateReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleSyncPermissionsReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleUpdateReqVO;
import com.ai.gateway.module.system.role.controller.admin.vo.SystemRoleUpdateStatusReqVO;
import com.ai.gateway.module.system.role.dal.dataobject.SystemRoleDO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 角色管理测试，锁定内置保护、受限删除、可授予子集与授权版本规则。
 */
@ExtendWith(MockitoExtension.class)
class SystemRoleServiceImplTest {
    /** 角色事务仓库。 */
@Mock private SystemRoleManagementRepository repository;
    /** 操作者实时权限查询。 */
@Mock private SystemAuthorizationQueryService authorizationQueryService;
    /** 被测角色服务。 */
    private SystemRoleServiceImpl roleService;
    /** 系统审计服务。 */
@Mock private SystemAuditService auditService;

    /** 创建角色服务。 */
    @BeforeEach
    void setUp() {
        roleService = new SystemRoleServiceImpl(repository, authorizationQueryService);
        roleService.setAuditService(auditService);
    }

    /** 创建角色应保存规范化编码且初始授权版本为零。 */
    @Test
    void createRole_shouldNormalizeImmutableCode() {
        SystemRoleCreateReqVO req = new SystemRoleCreateReqVO();
        req.setCode("  Ops_Admin  ");
        req.setName("运维管理员");
        req.setDescription("受控运维权限");
        req.setEnabled(true);
        when(repository.insertRole(any())).thenReturn(9L);

        assertEquals(9L, roleService.createRole(7L, req));

        ArgumentCaptor<SystemRoleDO> captor = ArgumentCaptor.forClass(SystemRoleDO.class);
        verify(repository).insertRole(captor.capture());
        assertEquals("Ops_Admin", captor.getValue().getCode());
        assertEquals("ops_admin", captor.getValue().getNormalizedCode());
        assertEquals(0, captor.getValue().getAuthorizationVersion());
    }

    /** 角色资料审计必须保留名称和描述的安全前后快照。 */
    @Test
    void updateRole_shouldRecordProfileBeforeAndAfter() {
        SystemRoleDO role = role(2L, 0);
        role.setName("旧角色名");
        role.setDescription("旧描述");
        when(repository.findRole(2L)).thenReturn(role);
        SystemRoleUpdateReqVO req = new SystemRoleUpdateReqVO();
        req.setId(2L);
        req.setName("新角色名");
        req.setDescription("新描述");

        roleService.updateRole(7L, req);

        ArgumentCaptor<SystemAuditCommand> captor = ArgumentCaptor.forClass(SystemAuditCommand.class);
        verify(auditService).record(captor.capture());
        assertEquals(Map.of("displayName", "旧角色名", "description", "旧描述"),
                captor.getValue().getSummary().get("before"));
        assertEquals(Map.of("displayName", "新角色名", "description", "新描述"),
                captor.getValue().getSummary().get("after"));
    }

    /** 角色状态审计必须明确记录启用状态的变化边界。 */
    @Test
    void updateStatus_shouldRecordEnabledBeforeAndAfter() {
        SystemRoleDO role = role(2L, 0);
        when(repository.findRole(2L)).thenReturn(role);
        SystemRoleUpdateStatusReqVO req = new SystemRoleUpdateStatusReqVO();
        req.setId(2L);
        req.setEnabled(false);

        roleService.updateStatus(7L, req);

        ArgumentCaptor<SystemAuditCommand> captor = ArgumentCaptor.forClass(SystemAuditCommand.class);
        verify(auditService).record(captor.capture());
        assertEquals(Map.of("enabled", true), captor.getValue().getSummary().get("before"));
        assertEquals(Map.of("enabled", false), captor.getValue().getSummary().get("after"));
    }

    /** 内置角色不允许删除。 */
    @Test
    void deleteRole_shouldRejectBuiltInRole() {
        SystemRoleDO role = role(1L, 0);
        role.setBuiltIn(true);
        role.setEnabled(false);
        when(repository.findRole(1L)).thenReturn(role);

        ServiceException error = assertThrows(ServiceException.class, () -> roleService.deleteRole(7L, 1L));

        assertEquals("内置角色不能删除", error.getMessage());
    }

    /** 自定义角色必须已禁用且没有关联用户才允许删除。 */
    @Test
    void deleteRole_shouldRequireDisabledAndUnusedRole() {
        SystemRoleDO role = role(2L, 0);
        when(repository.findRole(2L)).thenReturn(role);

        assertThrows(ServiceException.class, () -> roleService.deleteRole(7L, 2L));

        role.setEnabled(false);
        when(repository.countUsers(2L)).thenReturn(1L);
        assertThrows(ServiceException.class, () -> roleService.deleteRole(7L, 2L));
        verify(repository, never()).deleteRole(any());
    }

    /** 角色权限旧版本必须拒绝且不替换关系。 */
    @Test
    void syncPermissions_shouldRejectStaleVersion() {
        when(repository.findRole(2L)).thenReturn(role(2L, 4));
        SystemRoleSyncPermissionsReqVO req = permissionsReq(2L, 3, List.of(5L));

        ServiceException error = assertThrows(ServiceException.class,
                () -> roleService.syncPermissions(7L, req));

        assertEquals(409, error.getCode());
        verify(repository, never()).replacePermissions(any(), any());
    }

    /** 非超级管理员只能授予自己当前拥有的权限。 */
    @Test
    void syncPermissions_shouldRejectPermissionOutsideOperatorSubset() {
        when(repository.findRole(2L)).thenReturn(role(2L, 4));
        when(repository.findPermissions(List.of(5L))).thenReturn(List.of(permission(5L, "system:user:create")));
        when(repository.operatorHasRole(7L, "super_admin")).thenReturn(false);
        when(authorizationQueryService.getPermissionCodes(7L)).thenReturn(List.of("system:user:read"));
        SystemRoleSyncPermissionsReqVO req = permissionsReq(2L, 4, List.of(5L));

        ServiceException error = assertThrows(ServiceException.class,
                () -> roleService.syncPermissions(7L, req));

        assertEquals(403, error.getCode());
    }

    /** 合法权限集合先抢占版本再整体替换。 */
    @Test
    void syncPermissions_shouldAdvanceVersionBeforeReplacingSet() {
        when(repository.findRole(2L)).thenReturn(role(2L, 4));
        when(repository.findPermissionsByRoleId(2L)).thenReturn(List.of(permission(4L, "system:user:create")));
        when(repository.findPermissions(List.of(5L))).thenReturn(List.of(permission(5L, "system:user:read")));
        when(repository.operatorHasRole(7L, "super_admin")).thenReturn(false);
        when(authorizationQueryService.getPermissionCodes(7L)).thenReturn(List.of("system:user:read"));
        when(repository.advanceAuthorizationVersion(2L, 4)).thenReturn(true);
        SystemRoleSyncPermissionsReqVO req = permissionsReq(2L, 4, List.of(5L));

        roleService.syncPermissions(7L, req);

        verify(repository).replacePermissions(2L, List.of(5L));
        ArgumentCaptor<SystemAuditCommand> captor = ArgumentCaptor.forClass(SystemAuditCommand.class);
        verify(auditService).record(captor.capture());
        assertEquals(Map.of("permissions", List.of("system:user:create")),
                captor.getValue().getSummary().get("before"));
        assertEquals(Map.of("permissions", List.of("system:user:read")),
                captor.getValue().getSummary().get("after"));
    }

    /** 创建角色权限同步请求。 */
    private SystemRoleSyncPermissionsReqVO permissionsReq(Long id, int version, List<Long> permissionIds) {
        SystemRoleSyncPermissionsReqVO req = new SystemRoleSyncPermissionsReqVO();
        req.setId(id);
        req.setAuthorizationVersion(version);
        req.setPermissionIds(permissionIds);
        return req;
    }

    /** 创建默认启用的自定义测试角色。 */
    private SystemRoleDO role(Long id, int version) {
        SystemRoleDO role = new SystemRoleDO();
        role.setId(id);
        role.setCode("role_" + id);
        role.setNormalizedCode("role_" + id);
        role.setBuiltIn(false);
        role.setEnabled(true);
        role.setAuthorizationVersion(version);
        return role;
    }

    /** 创建测试权限实体。 */
    private SystemPermissionDO permission(Long id, String code) {
        SystemPermissionDO permission = new SystemPermissionDO();
        permission.setId(id);
        permission.setCode(code);
        return permission;
    }
}
