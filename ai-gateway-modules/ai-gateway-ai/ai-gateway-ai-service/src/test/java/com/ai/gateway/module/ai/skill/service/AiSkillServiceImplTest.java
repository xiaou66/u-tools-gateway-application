package com.ai.gateway.module.ai.skill.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillCreateReqVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillUpdateReqVO;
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

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AI Skill 服务测试，验证 Skill 内容配置与标签、状态、唯一性规则保持一致。
 */
@ExtendWith(MockitoExtension.class)
class AiSkillServiceImplTest {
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
     * 被测 Skill 服务。
     */
    @InjectMocks
    private AiSkillServiceImpl skillService;

    /**
     * 更新 Skill 后应触发两类标签替换。
     */
    @Test
    void updateSkill_shouldReplaceTags() {
        AdminAiSkillUpdateReqVO req = new AdminAiSkillUpdateReqVO();
        req.setId(20L);
        req.setKey("spring-review");
        req.setName("Spring Review");
        req.setType("PROMPT");
        req.setVersion("1.0.0");
        req.setContent("review");
        req.setContentFormat("MARKDOWN");
        req.setTagNames(List.of("review"));
        when(skillMapper.selectById(20L)).thenReturn(skill(20L));
        when(skillMapper.selectByKey("spring-review")).thenReturn(Optional.of(skill(20L)));

        skillService.updateSkill(req);

        verify(skillMapper).updateById(any(AiSkillDO.class));
        verify(tagApi, org.mockito.Mockito.times(2)).replaceTags(any());
    }

    /**
     * 创建 Skill 时保存标签，后续 Capability 通过 refId 指向该 Skill 才能返回真实内容。
     */
    @Test
    void createSkill_shouldSaveTags() {
        AdminAiSkillCreateReqVO req = new AdminAiSkillCreateReqVO();
        req.setKey("spring-review");
        req.setName("Spring Review");
        req.setType("PROMPT");
        req.setVersion("1.0.0");
        req.setContent("review");
        req.setContentFormat("MARKDOWN");
        req.setTagNames(List.of("review"));
        req.setTechStackNames(List.of("Java"));
        when(skillMapper.selectByKey("spring-review")).thenReturn(Optional.empty());
        doAnswer(invocation -> {
            AiSkillDO skill = invocation.getArgument(0, AiSkillDO.class);
            skill.setId(21L);
            return 1;
        }).when(skillMapper).insert(any(AiSkillDO.class));

        skillService.createSkill(req);

        verify(tagApi, times(2)).replaceTags(any());
    }

    /**
     * Skill key 必须唯一，否则 Capability.refId 和 key 检索会无法稳定定位同一份内容。
     */
    @Test
    void createSkill_shouldRejectDuplicateKey() {
        AdminAiSkillCreateReqVO req = new AdminAiSkillCreateReqVO();
        req.setKey("spring-review");
        req.setName("Spring Review");
        req.setType("PROMPT");
        req.setVersion("1.0.0");
        req.setContent("review");
        req.setContentFormat("MARKDOWN");
        when(skillMapper.selectByKey("spring-review")).thenReturn(Optional.of(skill(22L)));

        assertThrows(ServiceException.class, () -> skillService.createSkill(req));
    }

    /**
     * Skill 状态只允许启用或禁用，运行态上下文不会读取生命周期不明确的内容。
     */
    @Test
    void updateSkillStatus_shouldAcceptEnableAndDisable() {
        when(skillMapper.selectById(23L)).thenReturn(skill(23L));
        skillService.updateSkillStatus(statusReq(23L, CommonStatusEnum.ENABLE.getStatus()));
        skillService.updateSkillStatus(statusReq(23L, CommonStatusEnum.DISABLE.getStatus()));

        verify(skillMapper, times(2)).updateById(any(AiSkillDO.class));
    }

    private AdminAiUpdateStatusReqVO statusReq(Long id, Integer status) {
        AdminAiUpdateStatusReqVO req = new AdminAiUpdateStatusReqVO();
        req.setId(id);
        req.setStatus(status);
        return req;
    }

    private AiSkillDO skill(Long id) {
        AiSkillDO skill = new AiSkillDO();
        skill.setId(id);
        skill.setKey("spring-review");
        return skill;
    }
}
