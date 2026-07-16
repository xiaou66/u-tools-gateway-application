package com.ai.gateway.module.system.user.service;

import com.ai.gateway.module.system.api.user.event.SystemUserDisabledEvent;
import com.ai.gateway.module.system.role.dal.mapper.SystemRoleMapper;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserOptionPageReqVO;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import com.ai.gateway.module.system.user.dal.mapper.SystemUserMapper;
import com.ai.gateway.module.system.user.dal.mapper.SystemUserRoleMapper;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;
import static org.mockito.Mockito.mock;

/** 用户事务仓库测试，验证同步禁用事件结果会返回系统域。 */
class SystemUserManagementRepositoryTest {
    /** 初始化 Lambda 字段解析所需的生产实体元数据。 */
    @BeforeAll
    static void initializeTableMetadata() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), "SystemUserManagementRepositoryTest"),
                SystemUserDO.class);
    }

    /** 用户选项必须匹配用户名或显示名称，包含全部状态并稳定倒序。 */
    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void pageUserOptions_shouldSearchAllStatusesInStableDescendingOrder() {
        SystemUserMapper userMapper = mock(SystemUserMapper.class);
        SystemUserManagementRepository repository = new SystemUserManagementRepository(
                userMapper, mock(SystemUserRoleMapper.class), mock(SystemRoleMapper.class));
        SystemUserOptionPageReqVO req = new SystemUserOptionPageReqVO();
        req.setPageNo(2);
        req.setPageSize(20);
        req.setKeyword("成员");
        Page<SystemUserDO> result = new Page<>(2, 20);
        when(userMapper.selectPage(any(Page.class), any(Wrapper.class))).thenReturn(result);

        assertEquals(result, repository.pageUserOptions(req));

        ArgumentCaptor<Page<SystemUserDO>> pageCaptor = ArgumentCaptor.forClass(Page.class);
        ArgumentCaptor<Wrapper<SystemUserDO>> queryCaptor = ArgumentCaptor.forClass(Wrapper.class);
        verify(userMapper).selectPage(pageCaptor.capture(), queryCaptor.capture());
        assertEquals(2, pageCaptor.getValue().getCurrent());
        assertEquals(20, pageCaptor.getValue().getSize());
        String sql = queryCaptor.getValue().getSqlSegment();
        assertTrue(sql.contains("username") && sql.contains("display_name"));
        assertTrue(sql.contains("create_time") && sql.contains("id"));
        assertFalse(sql.contains("enabled"));
    }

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
