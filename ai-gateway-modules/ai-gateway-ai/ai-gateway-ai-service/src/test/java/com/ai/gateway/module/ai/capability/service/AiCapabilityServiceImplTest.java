package com.ai.gateway.module.ai.capability.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityCreateReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityUpdateReqVO;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityDO;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityMapper;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.skill.dal.dataobject.AiSkillDO;
import com.ai.gateway.module.ai.skill.dal.mapper.AiSkillMapper;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AI 能力服务测试，验证能力索引会统一处理引用校验、风险等级、标签和状态规则。
 */
@ExtendWith(MockitoExtension.class)
class AiCapabilityServiceImplTest {
    /**
     * 能力 Mapper。
     */
    @Mock
    private AiCapabilityMapper capabilityMapper;

    /**
     * Skill Mapper。
     */
    @Mock
    private AiSkillMapper skillMapper;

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
     * SKILL 类型能力必须指向存在的 Skill。
     */
    @Test
    void createCapability_shouldRejectMissingSkillRef() {
        AdminAiCapabilityCreateReqVO req = new AdminAiCapabilityCreateReqVO();
        req.setKey("missing-skill");
        req.setName("缺失 Skill");
        req.setType("SKILL");
        req.setRefId(404L);
        req.setRiskLevel("low");
        when(capabilityMapper.selectByKey("missing-skill")).thenReturn(Optional.empty());
        when(skillMapper.selectById(404L)).thenReturn(null);

        assertThrows(ServiceException.class, () -> capabilityService.createCapability(req));
    }

    /**
     * 创建 SKILL 能力时必须保存能力标签，推荐链路后续会按这些标签做筛选。
     */
    @Test
    void createCapability_shouldSaveTags() {
        AdminAiCapabilityCreateReqVO req = capabilityCreateReq("spring-review-capability", 30L);
        req.setTagNames(List.of("review"));
        req.setTechStackNames(List.of("Java"));
        when(capabilityMapper.selectByKey("spring-review-capability")).thenReturn(Optional.empty());
        when(skillMapper.selectById(30L)).thenReturn(skill(30L));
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
        req.setType("SKILL");
        req.setRefId(30L);
        req.setRiskLevel("low");
        req.setTagNames(List.of("review", "spring"));
        when(capabilityMapper.selectById(41L)).thenReturn(capability(41L, "spring-review-capability"));
        when(capabilityMapper.selectByKey("spring-review-capability"))
                .thenReturn(Optional.of(capability(41L, "spring-review-capability")));
        when(skillMapper.selectById(30L)).thenReturn(skill(30L));

        capabilityService.updateCapability(req);

        verify(capabilityMapper).updateById(any(AiCapabilityDO.class));
        verify(tagApi, times(2)).replaceTags(any());
    }

    /**
     * 能力 key 必须唯一，否则场景绑定和运行态返回会出现重复能力标识。
     */
    @Test
    void createCapability_shouldRejectDuplicateKey() {
        AdminAiCapabilityCreateReqVO req = capabilityCreateReq("spring-review-capability", 30L);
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

    private AdminAiCapabilityCreateReqVO capabilityCreateReq(String key, Long refId) {
        AdminAiCapabilityCreateReqVO req = new AdminAiCapabilityCreateReqVO();
        req.setKey(key);
        req.setName("Spring Review Capability");
        req.setType("SKILL");
        req.setRefId(refId);
        req.setRiskLevel("low");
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

    private AiSkillDO skill(Long id) {
        AiSkillDO skill = new AiSkillDO();
        skill.setId(id);
        return skill;
    }
}
