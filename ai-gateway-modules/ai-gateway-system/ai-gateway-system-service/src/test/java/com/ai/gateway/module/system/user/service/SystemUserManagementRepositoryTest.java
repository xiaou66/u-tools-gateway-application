package com.ai.gateway.module.system.user.service;

import com.ai.gateway.module.system.api.user.event.SystemUserDisabledEvent;
import com.ai.gateway.module.system.role.dal.mapper.SystemRoleMapper;
import com.ai.gateway.module.system.user.dal.mapper.SystemUserMapper;
import com.ai.gateway.module.system.user.dal.mapper.SystemUserRoleMapper;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

/** 用户事务仓库测试，验证同步禁用事件结果会返回系统域。 */
class SystemUserManagementRepositoryTest {
    /** 监听器回填的 MCP Token 数量必须成为用户禁用审计输入。 */
    @Test
    void publishUserDisabled_shouldReturnListenerAffectedTokenCount() {
        SystemUserManagementRepository repository = new SystemUserManagementRepository(
                mock(SystemUserMapper.class), mock(SystemUserRoleMapper.class), mock(SystemRoleMapper.class));
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        org.mockito.Mockito.doAnswer(invocation -> {
            SystemUserDisabledEvent event = invocation.getArgument(0, SystemUserDisabledEvent.class);
            event.reportAffectedTokenCount(5L);
            return null;
        }).when(publisher).publishEvent(org.mockito.ArgumentMatchers.any(SystemUserDisabledEvent.class));
        repository.setEventPublisher(publisher);

        long affected = repository.publishUserDisabled(8L, 7L);

        assertEquals(5L, affected);
    }
}
