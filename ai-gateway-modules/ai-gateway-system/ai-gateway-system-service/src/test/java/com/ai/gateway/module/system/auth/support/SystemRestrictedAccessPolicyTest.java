package com.ai.gateway.module.system.auth.support;

import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import com.ai.gateway.module.system.user.dal.mapper.SystemUserMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 首次改密访问策略测试，确保受限登录态不能绕过前端进入业务接口。
 */
class SystemRestrictedAccessPolicyTest {
    /** 受限用户只允许身份查询、改密和退出。 */
    @Test
    void checkAccess_shouldAllowOnlyRestrictedAuthenticationPathsBeforePasswordChange() {
        SystemUserMapper userMapper = mock(SystemUserMapper.class);
        SystemUserDO user = new SystemUserDO();
        user.setId(7L);
        user.setEnabled(true);
        user.setForcePasswordChange(true);
        when(userMapper.selectById(7L)).thenReturn(user);
        SystemRestrictedAccessPolicy policy = new SystemRestrictedAccessPolicy(userMapper);

        assertDoesNotThrow(() -> policy.checkAccess(7L, "/admin/system/auth/me"));
        assertDoesNotThrow(() -> policy.checkAccess(7L, "/admin/system/auth/change-password"));
        assertDoesNotThrow(() -> policy.checkAccess(7L, "/admin/system/auth/logout"));
        ServiceException error = assertThrows(ServiceException.class,
                () -> policy.checkAccess(7L, "/admin/system/users/page"));

        assertEquals(403, error.getCode());
        assertEquals("首次登录必须先修改密码", error.getMessage());
    }

    /** 禁用用户即使仍持有 Token 也必须按未授权处理。 */
    @Test
    void checkAccess_shouldRejectDisabledUserAsUnauthorized() {
        SystemUserMapper userMapper = mock(SystemUserMapper.class);
        SystemUserDO user = new SystemUserDO();
        user.setId(7L);
        user.setEnabled(false);
        when(userMapper.selectById(7L)).thenReturn(user);
        SystemRestrictedAccessPolicy policy = new SystemRestrictedAccessPolicy(userMapper);

        ServiceException error = assertThrows(ServiceException.class,
                () -> policy.checkAccess(7L, "/admin/system/auth/me"));

        assertEquals(401, error.getCode());
    }
}
