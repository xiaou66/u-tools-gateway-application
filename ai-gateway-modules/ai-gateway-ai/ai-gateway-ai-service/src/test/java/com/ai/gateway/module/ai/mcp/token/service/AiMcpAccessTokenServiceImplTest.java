package com.ai.gateway.module.ai.mcp.token.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppCreateMcpAccessTokenReqVO;
import com.ai.gateway.module.ai.mcp.token.dal.dataobject.AiMcpAccessTokenDO;
import com.ai.gateway.module.ai.mcp.token.dal.mapper.AiMcpAccessTokenMapper;
import com.ai.gateway.module.ai.project.dal.dataobject.AiProjectDO;
import com.ai.gateway.module.ai.project.dal.mapper.AiProjectMapper;
import com.ai.gateway.module.ai.scenario.dal.mapper.AiScenarioMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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

    private AppCreateMcpAccessTokenReqVO createReq() {
        AppCreateMcpAccessTokenReqVO req = new AppCreateMcpAccessTokenReqVO();
        req.setName("本地 Codex");
        req.setProjectId(10L);
        return req;
    }
}
