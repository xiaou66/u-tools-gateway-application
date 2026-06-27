package com.ai.gateway.module.ai.skill.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.api.constants.AiModuleConstants;
import com.ai.gateway.module.ai.common.enums.AiSkillConstants;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillCreateReqVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillPageReqVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillRespVO;
import com.ai.gateway.module.ai.skill.controller.admin.vo.AdminAiSkillUpdateReqVO;
import com.ai.gateway.module.ai.skill.convert.AiSkillConvert;
import com.ai.gateway.module.ai.skill.dal.dataobject.AiSkillDO;
import com.ai.gateway.module.ai.skill.dal.mapper.AiSkillMapper;
import com.ai.gateway.module.system.api.tag.TagApi;
import com.ai.gateway.module.system.api.tag.constants.SystemTagConstants;
import com.ai.gateway.module.system.api.tag.dto.TagListReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagReplaceReqDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * AI Skill 服务实现，维护能力内容并同步标签字段。
 */
@Service
@RequiredArgsConstructor
public class AiSkillServiceImpl extends ServiceImpl<AiSkillMapper, AiSkillDO> implements AiSkillService {
    private final AiSkillMapper skillMapper;
    private final TagApi tagApi;

    /** 创建 Skill。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createSkill(AdminAiSkillCreateReqVO req) {
        validateCreateOrUpdate(req.getKey(), null, req.getType(), req.getContentFormat());
        AiSkillDO skill = AiSkillConvert.INSTANCE.toDO(req);
        skill.setStatus(CommonStatusEnum.ENABLE.getStatus());
        skillMapper.insert(skill);
        replaceSkillTags(skill.getId(), req.getTagNames(), req.getTechStackNames());
        return skill.getId();
    }

    /** 更新 Skill。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSkill(AdminAiSkillUpdateReqVO req) {
        validateSkillExists(req.getId());
        validateCreateOrUpdate(req.getKey(), req.getId(), req.getType(), req.getContentFormat());
        skillMapper.updateById(AiSkillConvert.INSTANCE.toDO(req));
        replaceSkillTags(req.getId(), req.getTagNames(), req.getTechStackNames());
    }

    /** 更新 Skill 状态。 */
    @Override
    public void updateSkillStatus(AdminAiUpdateStatusReqVO req) {
        validateStatus(req.getStatus());
        validateSkillExists(req.getId());
        AiSkillDO skill = new AiSkillDO();
        skill.setId(req.getId());
        skill.setStatus(req.getStatus());
        skillMapper.updateById(skill);
    }

    /** 获取 Skill 详情。 */
    @Override
    public AdminAiSkillRespVO getSkill(Long id) {
        AdminAiSkillRespVO resp = AiSkillConvert.INSTANCE.toRespVO(validateSkillExists(id));
        fillSkillTags(resp);
        return resp;
    }

    /** 分页查询 Skill。 */
    @Override
    public PageResult<AdminAiSkillRespVO> pageSkills(AdminAiSkillPageReqVO req) {
        Page<AiSkillDO> page = skillMapper.selectPage(
                new Page<>(req.getPageNo(), req.getPageSize()), req.getKeyword(), req.getType(), req.getStatus());
        List<AdminAiSkillRespVO> list = AiSkillConvert.INSTANCE.toRespVOList(page.getRecords());
        list.forEach(this::fillSkillTags);
        return new PageResult<>(list, page.getTotal());
    }

    private void validateCreateOrUpdate(String key, Long selfId, String type, String contentFormat) {
        validateKeyUnique(key, selfId);
        validateAllowed(AiSkillConstants.ALLOWED_TYPES, type, "Skill 类型不合法");
        validateAllowed(AiSkillConstants.ALLOWED_CONTENT_FORMATS, contentFormat, "内容格式不合法");
    }

    private void replaceSkillTags(Long skillId, List<String> tagNames, List<String> techStackNames) {
        replaceTags(skillId, SystemTagConstants.PURPOSE_GENERAL, tagNames);
        replaceTags(skillId, SystemTagConstants.PURPOSE_TECH_STACK, techStackNames);
    }

    private void replaceTags(Long skillId, String purpose, List<String> tagNames) {
        TagReplaceReqDTO req = new TagReplaceReqDTO();
        req.setModule(AiModuleConstants.TAG_MODULE_SKILL);
        req.setPurpose(purpose);
        req.setRefId(skillId);
        req.setTagNames(tagNames);
        tagApi.replaceTags(req);
    }

    private void fillSkillTags(AdminAiSkillRespVO resp) {
        resp.setTagNames(listTagNames(resp.getId(), SystemTagConstants.PURPOSE_GENERAL));
        resp.setTechStackNames(listTagNames(resp.getId(), SystemTagConstants.PURPOSE_TECH_STACK));
    }

    private List<String> listTagNames(Long skillId, String purpose) {
        TagListReqDTO req = new TagListReqDTO();
        req.setModule(AiModuleConstants.TAG_MODULE_SKILL);
        req.setPurpose(purpose);
        req.setRefId(skillId);
        return tagApi.listTags(req).stream().map(tag -> tag.getName()).toList();
    }

    private AiSkillDO validateSkillExists(Long id) {
        AiSkillDO skill = skillMapper.selectById(id);
        if (skill == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill 不存在");
        }
        return skill;
    }

    private void validateKeyUnique(String key, Long selfId) {
        skillMapper.selectByKey(key)
                .filter(skill -> !skill.getId().equals(selfId))
                .ifPresent(skill -> {
                    throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill 标识已存在");
                });
    }

    private void validateAllowed(java.util.Set<String> allowed, String value, String message) {
        if (allowed.contains(value)) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, message);
    }

    private void validateStatus(Integer status) {
        if (CommonStatusEnum.isEnable(status) || CommonStatusEnum.isDisable(status)) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "Skill 状态不合法");
    }
}
