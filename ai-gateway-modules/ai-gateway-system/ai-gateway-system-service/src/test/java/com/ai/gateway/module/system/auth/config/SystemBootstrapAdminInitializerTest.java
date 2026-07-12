package com.ai.gateway.module.system.auth.config;

import com.ai.gateway.module.system.auth.support.SystemPasswordService;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
 * 超级管理员引导测试，验证启动配置只在全新系统中被消费且不会泄露明文密码。
 */
@ExtendWith(MockitoExtension.class)
class SystemBootstrapAdminInitializerTest {
    /** 引导持久化边界。 */
    @Mock
    private SystemBootstrapAdminDataAccess dataAccess;
    /** 密码摘要边界。 */
    @Mock
    private SystemPasswordService passwordService;
    /** 引导配置。 */
    private SystemBootstrapAdminProperties properties;

    /**
     * 每个用例从完整且合规的引导配置开始。
     */
    @BeforeEach
    void setUp() {
        properties = new SystemBootstrapAdminProperties();
        properties.setUsername("Root.Admin");
        properties.setDisplayName("系统管理员");
        properties.setPassword("Temporary-8");
    }

    /**
     * 空用户表应创建强制改密的启用用户，并绑定内置超级管理员角色。
     */
    @Test
    void run_shouldCreateFirstSuperAdminWhenUserTableEmpty() throws Exception {
        when(dataAccess.countUsers()).thenReturn(0L);
        when(dataAccess.findRoleIdByNormalizedCode("super_admin")).thenReturn(7L);
        when(passwordService.encode("Temporary-8")).thenReturn("$argon2id$encoded");

        initializer().run(null);

        ArgumentCaptor<SystemUserDO> userCaptor = ArgumentCaptor.forClass(SystemUserDO.class);
        verify(dataAccess).createUserWithRole(userCaptor.capture(), org.mockito.ArgumentMatchers.eq(7L));
        SystemUserDO user = userCaptor.getValue();
        assertEquals("Root.Admin", user.getUsername());
        assertEquals("root.admin", user.getNormalizedUsername());
        assertEquals("$argon2id$encoded", user.getPasswordHash());
        assertTrue(user.getEnabled());
        assertTrue(user.getForcePasswordChange());
        assertEquals(0, user.getAuthorizationVersion());
        assertFalse(user.toString().contains("Temporary-8"));
    }

    /**
     * 已存在用户时不得读取角色、摘要密码或写入任何引导数据。
     */
    @Test
    void run_shouldIgnoreBootstrapConfigurationWhenUserTableNotEmpty() throws Exception {
        when(dataAccess.countUsers()).thenReturn(1L);

        initializer().run(null);

        verify(dataAccess, never()).createUserWithRole(any(), any());
        verifyNoInteractions(passwordService);
    }

    /**
     * 配置缺失时不应创建不完整账号。
     */
    @Test
    void run_shouldNotCreateAdminWhenConfigurationMissing() throws Exception {
        properties.setPassword(null);
        when(dataAccess.countUsers()).thenReturn(0L);

        initializer().run(null);

        verify(dataAccess, never()).createUserWithRole(any(), any());
        verifyNoInteractions(passwordService);
    }

    /**
     * 密码策略允许空格且不强制字符类型，完整的纯空格密码不能被误判为缺失配置。
     */
    @Test
    void run_shouldAllowSpacesWhenPasswordLengthIsValid() throws Exception {
        properties.setPassword("        ");
        when(dataAccess.countUsers()).thenReturn(0L);
        when(dataAccess.findRoleIdByNormalizedCode("super_admin")).thenReturn(7L);
        when(passwordService.encode("        ")).thenReturn("$argon2id$encoded");

        initializer().run(null);

        verify(dataAccess).createUserWithRole(any(), org.mockito.ArgumentMatchers.eq(7L));
    }

    /**
     * 引导密码违反长度策略时必须明确终止启动，不能静默创建弱账号。
     */
    @Test
    void run_shouldFailWhenPasswordViolatesPolicy() {
        properties.setPassword("short");
        when(dataAccess.countUsers()).thenReturn(0L);

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> initializer().run(null));

        assertEquals("引导管理员密码必须为 8 到 32 个字符", error.getMessage());
        verify(dataAccess, never()).createUserWithRole(any(), any());
        verifyNoInteractions(passwordService);
    }

    /**
     * 密码包含完整用户名时必须明确失败，匹配规则忽略大小写。
     */
    @Test
    void run_shouldFailWhenPasswordContainsUsername() {
        properties.setPassword("xxROOT.ADMINyy");
        when(dataAccess.countUsers()).thenReturn(0L);

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> initializer().run(null));

        assertEquals("引导管理员密码不能包含完整用户名", error.getMessage());
        verify(dataAccess, never()).createUserWithRole(any(), any());
    }

    /**
     * 创建公开启动入口，保持测试只观察持久化边界。
     */
    private SystemBootstrapAdminInitializer initializer() {
        return new SystemBootstrapAdminInitializer(properties, dataAccess, passwordService);
    }
}
