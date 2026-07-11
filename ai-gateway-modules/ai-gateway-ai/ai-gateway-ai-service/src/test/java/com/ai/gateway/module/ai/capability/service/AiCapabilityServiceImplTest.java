package com.ai.gateway.module.ai.capability.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityCreateReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityResourceBindReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityResourceUnbindReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityUpdateReqVO;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityDO;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityResourceRelDO;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityMapper;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityResourceRelMapper;
import com.ai.gateway.module.ai.common.enums.AiCapabilityTypeConstants;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpToolDO;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpServerMapper;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpToolMapper;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiInstalledSkillDO;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiInstalledSkillMapper;
import com.ai.gateway.module.system.api.tag.TagApi;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AI 能力服务测试，验证能力包本体和资源实时绑定规则。
 */
@ExtendWith(MockitoExtension.class)
class AiCapabilityServiceImplTest {
    /**
     * 能力 Mapper。
     */
    @Mock
    private AiCapabilityMapper capabilityMapper;

    /**
     * 能力资源关系 Mapper。
     */
    @Mock
    private AiCapabilityResourceRelMapper resourceRelMapper;

    /**
     * 运行态 Skill Mapper。
     */
    @Mock
    private AiInstalledSkillMapper installedSkillMapper;

    /**
     * 外部 MCP Server Mapper。
     */
    @Mock
    private AiMcpServerMapper mcpServerMapper;

    /**
     * 外部 MCP Tool Mapper。
     */
    @Mock
    private AiMcpToolMapper mcpToolMapper;

    /**
     * 标签跨模块 API。
     */
    @Mock
    private TagApi tagApi;

    /**
     * 被测能力服务。
     */
    @InjectMocks
    private AiCapabilityServiceImpl capabilityService;

    /**
     * 能力本体允许先创建为空能力包，资源组合由后续绑定关系维护。
     */
    @Test
    void createCapability_shouldAllowEmptyCapabilityPackage() {
        AdminAiCapabilityCreateReqVO req = capabilityCreateReq("java-debug-capability");
        when(capabilityMapper.selectByKey("java-debug-capability")).thenReturn(Optional.empty());
        doAnswer(invocation -> {
            AiCapabilityDO capability = invocation.getArgument(0, AiCapabilityDO.class);
            capability.setId(40L);
            return 1;
        }).when(capabilityMapper).insert(any(AiCapabilityDO.class));

        Long id = capabilityService.createCapability(req);

        assertEquals(40L, id);
        verify(capabilityMapper).insert(any(AiCapabilityDO.class));
    }

    /**
     * 创建能力时必须保存能力标签，推荐链路后续会按这些标签做筛选。
     */
    @Test
    void createCapability_shouldSaveTags() {
        AdminAiCapabilityCreateReqVO req = capabilityCreateReq("spring-review-capability");
        req.setTagNames(List.of("review"));
        req.setTechStackNames(List.of("Java"));
        when(capabilityMapper.selectByKey("spring-review-capability")).thenReturn(Optional.empty());
        doAnswer(invocation -> {
            AiCapabilityDO capability = invocation.getArgument(0, AiCapabilityDO.class);
            capability.setId(40L);
            return 1;
        }).when(capabilityMapper).insert(any(AiCapabilityDO.class));

        Long id = capabilityService.createCapability(req);

        assertEquals(40L, id);
        verify(tagApi, times(2)).replaceTags(any());
    }

    /**
     * 更新能力时标签必须替换而不是追加，避免旧能力标签继续影响场景推荐结果。
     */
    @Test
    void updateCapability_shouldReplaceTags() {
        AdminAiCapabilityUpdateReqVO req = new AdminAiCapabilityUpdateReqVO();
        req.setId(41L);
        req.setKey("spring-review-capability");
        req.setName("Spring Review Capability");
        req.setRiskLevel("low");
        req.setTagNames(List.of("review", "spring"));
        when(capabilityMapper.selectById(41L)).thenReturn(capability(41L, "spring-review-capability"));
        when(capabilityMapper.selectByKey("spring-review-capability"))
                .thenReturn(Optional.of(capability(41L, "spring-review-capability")));

        capabilityService.updateCapability(req);

        verify(capabilityMapper).updateById(any(AiCapabilityDO.class));
        verify(tagApi, times(2)).replaceTags(any());
    }

    /**
     * 能力 key 必须唯一，否则场景绑定和运行态返回会出现重复能力标识。
     */
    @Test
    void createCapability_shouldRejectDuplicateKey() {
        AdminAiCapabilityCreateReqVO req = capabilityCreateReq("spring-review-capability");
        when(capabilityMapper.selectByKey("spring-review-capability"))
                .thenReturn(Optional.of(capability(42L, "spring-review-capability")));

        assertThrows(ServiceException.class, () -> capabilityService.createCapability(req));
    }

    /**
     * 能力状态只允许启用或禁用，运行态只返回启用能力并按风险等级进一步过滤。
     */
    @Test
    void updateCapabilityStatus_shouldAcceptEnableAndDisable() {
        when(capabilityMapper.selectById(43L)).thenReturn(capability(43L, "review-capability"));
        capabilityService.updateCapabilityStatus(statusReq(43L, CommonStatusEnum.ENABLE.getStatus()));
        capabilityService.updateCapabilityStatus(statusReq(43L, CommonStatusEnum.DISABLE.getStatus()));

        verify(capabilityMapper, times(2)).updateById(any(AiCapabilityDO.class));
    }

    /**
     * 绑定 Skill 资源时只校验 Skill 存在，不要求 Skill 必须启用。
     */
    @Test
    void bindCapabilityResource_shouldAllowDisabledSkillCandidate() {
        AdminAiCapabilityResourceBindReqVO req = bindReq(50L, AiCapabilityTypeConstants.SKILL, 60L);
        when(capabilityMapper.selectById(50L)).thenReturn(capability(50L, "java-debug"));
        when(installedSkillMapper.selectById(60L)).thenReturn(skill(60L));
        when(resourceRelMapper.selectOne(50L, AiCapabilityTypeConstants.SKILL, 60L)).thenReturn(Optional.empty());

        capabilityService.bindCapabilityResource(req);

        verify(resourceRelMapper).insert(any(AiCapabilityResourceRelDO.class));
    }

    /**
     * 重复绑定按成功处理，实时保存重试不会制造重复关系。
     */
    @Test
    void bindCapabilityResource_shouldIgnoreExistingRelation() {
        AdminAiCapabilityResourceBindReqVO req = bindReq(50L, AiCapabilityTypeConstants.SKILL, 60L);
        when(capabilityMapper.selectById(50L)).thenReturn(capability(50L, "java-debug"));
        when(installedSkillMapper.selectById(60L)).thenReturn(skill(60L));
        when(resourceRelMapper.selectOne(50L, AiCapabilityTypeConstants.SKILL, 60L))
                .thenReturn(Optional.of(resourceRel(50L, AiCapabilityTypeConstants.SKILL, 60L, 0)));

        capabilityService.bindCapabilityResource(req);

        verify(resourceRelMapper, never()).insert(any(AiCapabilityResourceRelDO.class));
    }

    /**
     * 解绑不存在关系按成功处理，保证前端回滚重试不会产生额外错误。
     */
    @Test
    void unbindCapabilityResource_shouldBeIdempotent() {
        AdminAiCapabilityResourceUnbindReqVO req = unbindReq(50L, AiCapabilityTypeConstants.SKILL, 60L);
        when(capabilityMapper.selectById(50L)).thenReturn(capability(50L, "java-debug"));

        capabilityService.unbindCapabilityResource(req);

        verify(resourceRelMapper).deleteByResource(50L, AiCapabilityTypeConstants.SKILL, 60L);
    }

    /**
     * 绑定整个 MCP Server 时应清理该 Server 下已有 Tool 绑定，避免授权语义重复。
     */
    @Test
    void bindCapabilityResource_shouldClearChildToolRelationsWhenBindingMcpServer() {
        AdminAiCapabilityResourceBindReqVO req = bindReq(50L, AiCapabilityTypeConstants.MCP_SERVER, 70L);
        when(capabilityMapper.selectById(50L)).thenReturn(capability(50L, "java-debug"));
        when(mcpServerMapper.selectById(70L)).thenReturn(mcpServer(70L));
        when(mcpToolMapper.selectByServerId(70L)).thenReturn(List.of(mcpTool(71L, 70L)));
        when(resourceRelMapper.selectOne(50L, AiCapabilityTypeConstants.MCP_SERVER, 70L)).thenReturn(Optional.empty());

        capabilityService.bindCapabilityResource(req);

        verify(resourceRelMapper).deleteByResource(50L, AiCapabilityTypeConstants.MCP_TOOL, 71L);
        verify(resourceRelMapper).insert(any(AiCapabilityResourceRelDO.class));
    }

    private AdminAiCapabilityCreateReqVO capabilityCreateReq(String key) {
        AdminAiCapabilityCreateReqVO req = new AdminAiCapabilityCreateReqVO();
        req.setKey(key);
        req.setName("Spring Review Capability");
        req.setRiskLevel("low");
        return req;
    }

    private AdminAiCapabilityResourceBindReqVO bindReq(Long capabilityId, String resourceType, Long resourceId) {
        AdminAiCapabilityResourceBindReqVO req = new AdminAiCapabilityResourceBindReqVO();
        req.setCapabilityId(capabilityId);
        req.setResourceType(resourceType);
        req.setResourceId(resourceId);
        return req;
    }

    private AdminAiCapabilityResourceUnbindReqVO unbindReq(Long capabilityId, String resourceType, Long resourceId) {
        AdminAiCapabilityResourceUnbindReqVO req = new AdminAiCapabilityResourceUnbindReqVO();
        req.setCapabilityId(capabilityId);
        req.setResourceType(resourceType);
        req.setResourceId(resourceId);
        return req;
    }

    private AdminAiUpdateStatusReqVO statusReq(Long id, Integer status) {
        AdminAiUpdateStatusReqVO req = new AdminAiUpdateStatusReqVO();
        req.setId(id);
        req.setStatus(status);
        return req;
    }

    private AiCapabilityDO capability(Long id, String key) {
        AiCapabilityDO capability = new AiCapabilityDO();
        capability.setId(id);
        capability.setKey(key);
        return capability;
    }

    private AiCapabilityResourceRelDO resourceRel(Long capabilityId, String resourceType, Long resourceId, Integer priority) {
        AiCapabilityResourceRelDO rel = new AiCapabilityResourceRelDO();
        rel.setCapabilityId(capabilityId);
        rel.setResourceType(resourceType);
        rel.setResourceId(resourceId);
        rel.setPriority(priority);
        rel.setRequired(false);
        return rel;
    }

    private AiInstalledSkillDO skill(Long id) {
        AiInstalledSkillDO skill = new AiInstalledSkillDO();
        skill.setId(id);
        return skill;
    }

    private AiMcpServerDO mcpServer(Long id) {
        AiMcpServerDO server = new AiMcpServerDO();
        server.setId(id);
        return server;
    }

    private AiMcpToolDO mcpTool(Long id, Long serverId) {
        AiMcpToolDO tool = new AiMcpToolDO();
        tool.setId(id);
        tool.setServerId(serverId);
        return tool;
    }
}
