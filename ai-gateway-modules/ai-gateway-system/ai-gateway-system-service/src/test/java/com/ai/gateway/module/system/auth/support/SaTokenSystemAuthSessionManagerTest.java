package com.ai.gateway.module.system.auth.support;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.context.mock.SaRequestForMock;
import cn.dev33.satoken.context.mock.SaTokenContextMockUtil;
import cn.dev33.satoken.dao.SaTokenDaoDefaultImpl;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Sa-Token 会话适配器测试，使用真实内存 DAO 验证 Token 粒度注销语义。
 */
class SaTokenSystemAuthSessionManagerTest {
    /** 每个用例使用隔离的 Sa-Token 内存存储与请求上下文。 */
    @BeforeEach
    void setUp() {
        SaManager.setSaTokenDao(new SaTokenDaoDefaultImpl());
        SaTokenContextMockUtil.setMockContext();
    }

    /** 清理线程请求上下文，避免污染其他 Sa-Token 测试。 */
    @AfterEach
    void tearDown() {
        SaTokenContextMockUtil.clearContext();
    }

    /** 当前退出只能注销请求携带的 Token，不能影响同账号其他 Token。 */
    @Test
    void logoutCurrentToken_shouldKeepOtherDeviceTokenAlive() {
        loginWithToken("token-a");
        loginWithToken("token-b");
        currentRequest().headerMap.put(StpUtil.getTokenName(), "token-b");

        new SaTokenSystemAuthSessionManager().logoutCurrentToken();

        assertEquals("7", StpUtil.getLoginIdByToken("token-a"));
        assertNull(StpUtil.getLoginIdByToken("token-b"));
    }

    /** 为同一账号创建指定值的独立测试 Token。 */
    private void loginWithToken(String token) {
        StpUtil.login(7L, SaLoginParameter.create()
                .setToken(token)
                .setIsConcurrent(true)
                .setIsShare(false));
    }

    /** 获取当前可修改的 Sa-Token 模拟请求。 */
    private SaRequestForMock currentRequest() {
        return (SaRequestForMock) SaHolder.getRequest();
    }
}
