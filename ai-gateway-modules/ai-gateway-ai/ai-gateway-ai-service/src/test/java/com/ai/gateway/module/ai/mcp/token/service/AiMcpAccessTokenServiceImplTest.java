package com.ai.gateway.module.ai.mcp.token.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppCreateMcpAccessTokenReqVO;
import com.ai.gateway.module.ai.mcp.token.dal.dataobject.AiMcpAccessTokenDO;
import com.ai.gateway.module.ai.mcp.token.dal.mapper.AiMcpAccessTokenMapper;
import com.ai.gateway.module.ai.project.dal.dataobject.AiProjectDO;
import com.ai.gateway.module.ai.project.dal.mapper.AiProjectMapper;
import com.ai.gateway.module.ai.relation.dal.mapper.AiProjectScenarioRelMapper;
import com.ai.gateway.module.ai.scenario.dal.dataobject.AiScenarioDO;
import com.ai.gateway.module.ai.scenario.dal.mapper.AiScenarioMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * MCP Access Token 服务测试，验证用户令牌只保存哈希且默认永久有效。
 */
@ExtendWith(MockitoExtension.class)
class AiMcpAccessTokenServiceImplTest {
    /** MCP Token Mapper。 */
    @Mock
    private AiMcpAccessTokenMapper tokenMapper;

    /** 项目 Mapper。 */
    @Mock
    private AiProjectMapper projectMapper;

    /** 场景 Mapper。 */
    @Mock
    private AiScenarioMapper scenarioMapper;

    /** 项目场景关系 Mapper。 */
    @Mock
    private AiProjectScenarioRelMapper projectScenarioRelMapper;

    /** 被测 Token 服务。 */
    @InjectMocks
    private AiMcpAccessTokenServiceImpl tokenService;

    /**
     * 创建 Token 时返回明文一次，持久化对象只保存哈希。
     */
    @Test
    void createToken_shouldReturnPlainTokenOnceAndPersistHash() {
        AiProjectDO project = new AiProjectDO();
        project.setId(10L);
        project.setStatus(CommonStatusEnum.ENABLE.getStatus());
        when(projectMapper.selectById(10L)).thenReturn(project);
        doAnswer(invocation -> {
            AiMcpAccessTokenDO token = invocation.getArgument(0, AiMcpAccessTokenDO.class);
            token.setId(20L);
            return 1;
        }).when(tokenMapper).insert(any(AiMcpAccessTokenDO.class));
        AppCreateMcpAccessTokenReqVO req = createReq();

        var resp = tokenService.createToken(7L, req);

        assertNotNull(resp.getPlainToken());
        assertTrue(resp.getPlainToken().startsWith("uai_mcp_"));
        ArgumentCaptor<AiMcpAccessTokenDO> captor = ArgumentCaptor.forClass(AiMcpAccessTokenDO.class);
        verify(tokenMapper).insert(captor.capture());
        assertNull(captor.getValue().getExpiresAt());
        assertTrue(captor.getValue().getTokenHash().length() >= 64);
    }

    /**
     * 显式场景必须属于 Token 绑定项目，避免跨项目扩大工具范围。
     */
    @Test
    void createToken_shouldRejectScenarioOutsideProject() {
        AiProjectDO project = enabledProject(10L, "order-service", "java-bug-fix");
        AiScenarioDO scenario = enabledScenario(30L, "code-review");
        when(projectMapper.selectById(10L)).thenReturn(project);
        when(scenarioMapper.selectById(30L)).thenReturn(scenario);
        when(projectScenarioRelMapper.selectByUnique(10L, 30L)).thenReturn(Optional.empty());
        AppCreateMcpAccessTokenReqVO req = createReq();
        req.setScenarioId(30L);

        assertThrows(ServiceException.class, () -> tokenService.createToken(7L, req));
    }

    /**
     * 过期 Token 即使状态仍为启用也不得建立 MCP 会话。
     */
    @Test
    void authenticateAndResolve_shouldRejectExpiredToken() {
        String plainToken = "uai_mcp_expired";
        AiMcpAccessTokenDO token = enabledToken(plainToken);
        token.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(tokenMapper.selectByTokenHash(hash(plainToken))).thenReturn(Optional.of(token));

        assertThrows(ServiceException.class,
                () -> tokenService.authenticateAndResolve(plainToken, "127.0.0.1"));
    }

    /**
     * 未固定场景的 Token 每次认证都解析项目当前默认场景，使配置变化即时生效。
     */
    @Test
    void authenticateAndResolve_shouldUseCurrentProjectDefaultScenario() {
        String plainToken = "uai_mcp_default";
        AiMcpAccessTokenDO token = enabledToken(plainToken);
        AiProjectDO project = enabledProject(10L, "order-service", "java-bug-fix");
        AiScenarioDO scenario = enabledScenario(30L, "java-bug-fix");
        when(tokenMapper.selectByTokenHash(hash(plainToken))).thenReturn(Optional.of(token));
        when(projectMapper.selectById(10L)).thenReturn(project);
        when(scenarioMapper.selectByKey("java-bug-fix")).thenReturn(Optional.of(scenario));
        when(projectScenarioRelMapper.selectByUnique(10L, 30L)).thenReturn(Optional.of(new com.ai.gateway.module.ai.relation.dal.dataobject.AiProjectScenarioRelDO()));

        var context = tokenService.authenticateAndResolve(plainToken, "127.0.0.1");

        assertEquals(20L, context.tokenId());
        assertEquals(7L, context.userId());
        assertEquals("order-service", context.projectKey());
        assertEquals("java-bug-fix", context.scenarioKey());
        verify(tokenMapper).updateById(token);
        assertNotNull(token.getLastUsedTime());
        assertEquals("127.0.0.1", token.getLastUsedIp());
    }

    private AppCreateMcpAccessTokenReqVO createReq() {
        AppCreateMcpAccessTokenReqVO req = new AppCreateMcpAccessTokenReqVO();
        req.setName("本地 Codex");
        req.setProjectId(10L);
        return req;
    }

    private AiMcpAccessTokenDO enabledToken(String plainToken) {
        AiMcpAccessTokenDO token = new AiMcpAccessTokenDO();
        token.setId(20L);
        token.setUserId(7L);
        token.setProjectId(10L);
        token.setTokenHash(hash(plainToken));
        token.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return token;
    }

    private AiProjectDO enabledProject(Long id, String key, String defaultScenarioKey) {
        AiProjectDO project = new AiProjectDO();
        project.setId(id);
        project.setKey(key);
        project.setDefaultScenarioKey(defaultScenarioKey);
        project.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return project;
    }

    private AiScenarioDO enabledScenario(Long id, String key) {
        AiScenarioDO scenario = new AiScenarioDO();
        scenario.setId(id);
        scenario.setKey(key);
        scenario.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return scenario;
    }

    private String hash(String plainToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(plainToken.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
