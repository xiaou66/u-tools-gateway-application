package com.ai.gateway.module.ai.capability.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.api.constants.AiModuleConstants;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityCreateReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityPageReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityRespVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityUpdateReqVO;
import com.ai.gateway.module.ai.capability.convert.AiCapabilityConvert;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityDO;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityMapper;
import com.ai.gateway.module.ai.common.enums.AiCapabilityTypeConstants;
import com.ai.gateway.module.ai.common.enums.AiRiskLevelConstants;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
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
import java.util.Set;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * AI 能力服务实现，维护能力索引并校验底层引用对象。
 */
@Service
@RequiredArgsConstructor
public class AiCapabilityServiceImpl extends ServiceImpl<AiCapabilityMapper, AiCapabilityDO> implements AiCapabilityService {
    /** 第一批允许的能力类型集合。 */
    private static final Set<String> ALLOWED_TYPES = Set.of(
            AiCapabilityTypeConstants.SKILL,
            AiCapabilityTypeConstants.WORKFLOW_SKILL,
            AiCapabilityTypeConstants.HTTP_TOOL);

    private final AiCapabilityMapper capabilityMapper;
    private final AiSkillMapper skillMapper;
    private final TagApi tagApi;

    /** 创建能力。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createCapability(AdminAiCapabilityCreateReqVO req) {
        validateCreateOrUpdate(req.getKey(), null, req.getType(), req.getRefId(), req.getRiskLevel());
        AiCapabilityDO capability = AiCapabilityConvert.INSTANCE.toDO(req);
        capability.setStatus(CommonStatusEnum.ENABLE.getStatus());
        capabilityMapper.insert(capability);
        replaceCapabilityTags(capability.getId(), req.getTagNames(), req.getTechStackNames());
        return capability.getId();
    }

    /** 更新能力。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCapability(AdminAiCapabilityUpdateReqVO req) {
        validateCapabilityExists(req.getId());
        validateCreateOrUpdate(req.getKey(), req.getId(), req.getType(), req.getRefId(), req.getRiskLevel());
        capabilityMapper.updateById(AiCapabilityConvert.INSTANCE.toDO(req));
        replaceCapabilityTags(req.getId(), req.getTagNames(), req.getTechStackNames());
    }

    /** 更新能力状态。 */
    @Override
    public void updateCapabilityStatus(AdminAiUpdateStatusReqVO req) {
        validateStatus(req.getStatus());
        validateCapabilityExists(req.getId());
        AiCapabilityDO capability = new AiCapabilityDO();
        capability.setId(req.getId());
        capability.setStatus(req.getStatus());
        capabilityMapper.updateById(capability);
    }

    /** 获取能力详情。 */
    @Override
    public AdminAiCapabilityRespVO getCapability(Long id) {
        AdminAiCapabilityRespVO resp = AiCapabilityConvert.INSTANCE.toRespVO(validateCapabilityExists(id));
        fillCapabilityTags(resp);
        return resp;
    }

    /** 分页查询能力。 */
    @Override
    public PageResult<AdminAiCapabilityRespVO> pageCapabilities(AdminAiCapabilityPageReqVO req) {
        Page<AiCapabilityDO> page = capabilityMapper.selectPage(
                new Page<>(req.getPageNo(), req.getPageSize()),
                req.getKeyword(), req.getType(), req.getRiskLevel(), req.getStatus());
        List<AdminAiCapabilityRespVO> list = AiCapabilityConvert.INSTANCE.toRespVOList(page.getRecords());
        list.forEach(this::fillCapabilityTags);
        return new PageResult<>(list, page.getTotal());
    }

    private void validateCreateOrUpdate(String key, Long selfId, String type, Long refId, String riskLevel) {
        validateKeyUnique(key, selfId);
        validateAllowed(ALLOWED_TYPES, type, "能力类型不合法");
        validateAllowed(allRiskLevels(), riskLevel, "风险等级不合法");
        validateRef(type, refId);
    }

    private void validateRef(String type, Long refId) {
        if (!AiCapabilityTypeConstants.SKILL.equals(type) && !AiCapabilityTypeConstants.WORKFLOW_SKILL.equals(type)) {
            return;
        }
        if (skillMapper.selectById(refId) == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "能力引用的 Skill 不存在");
        }
    }

    private void replaceCapabilityTags(Long capabilityId, List<String> tagNames, List<String> techStackNames) {
        replaceTags(capabilityId, SystemTagConstants.PURPOSE_GENERAL, tagNames);
        replaceTags(capabilityId, SystemTagConstants.PURPOSE_TECH_STACK, techStackNames);
    }

    private void replaceTags(Long capabilityId, String purpose, List<String> tagNames) {
        TagReplaceReqDTO req = new TagReplaceReqDTO();
        req.setModule(AiModuleConstants.TAG_MODULE_CAPABILITY);
        req.setPurpose(purpose);
        req.setRefId(capabilityId);
        req.setTagNames(tagNames);
        tagApi.replaceTags(req);
    }

    private void fillCapabilityTags(AdminAiCapabilityRespVO resp) {
        resp.setTagNames(listTagNames(resp.getId(), SystemTagConstants.PURPOSE_GENERAL));
        resp.setTechStackNames(listTagNames(resp.getId(), SystemTagConstants.PURPOSE_TECH_STACK));
    }

    private List<String> listTagNames(Long capabilityId, String purpose) {
        TagListReqDTO req = new TagListReqDTO();
        req.setModule(AiModuleConstants.TAG_MODULE_CAPABILITY);
        req.setPurpose(purpose);
        req.setRefId(capabilityId);
        return tagApi.listTags(req).stream().map(tag -> tag.getName()).toList();
    }

    private AiCapabilityDO validateCapabilityExists(Long id) {
        AiCapabilityDO capability = capabilityMapper.selectById(id);
        if (capability == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "能力不存在");
        }
        return capability;
    }

    private void validateKeyUnique(String key, Long selfId) {
        capabilityMapper.selectByKey(key)
                .filter(capability -> !capability.getId().equals(selfId))
                .ifPresent(capability -> {
                    throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "能力标识已存在");
                });
    }

    private void validateAllowed(Set<String> allowed, String value, String message) {
        if (allowed.contains(value)) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, message);
    }

    private void validateStatus(Integer status) {
        if (CommonStatusEnum.isEnable(status) || CommonStatusEnum.isDisable(status)) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "能力状态不合法");
    }

    private Set<String> allRiskLevels() {
        return Set.of(
                AiRiskLevelConstants.LOW,
                AiRiskLevelConstants.MEDIUM,
                AiRiskLevelConstants.HIGH,
                AiRiskLevelConstants.CRITICAL);
    }
}
