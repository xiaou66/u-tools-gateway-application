package com.ai.gateway.module.ai.capability.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.api.constants.AiModuleConstants;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityCreateReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityPageReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityResourceBindReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityResourcePriorityReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityResourceRelRespVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityResourceUnbindReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityRespVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityUpdateReqVO;
import com.ai.gateway.module.ai.capability.convert.AiCapabilityConvert;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityDO;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityResourceRelDO;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityMapper;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityResourceRelMapper;
import com.ai.gateway.module.ai.common.enums.AiCapabilityTypeConstants;
import com.ai.gateway.module.ai.common.enums.AiRiskLevelConstants;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpToolDO;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpServerMapper;
import com.ai.gateway.module.ai.mcp.server.dal.mapper.AiMcpToolMapper;
import com.ai.gateway.module.ai.skill.source.dal.mapper.AiInstalledSkillMapper;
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
import java.util.Objects;
import java.util.Set;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * AI 能力服务实现，维护能力包本体和能力资源关系。
 */
@Service
@RequiredArgsConstructor
public class AiCapabilityServiceImpl extends ServiceImpl<AiCapabilityMapper, AiCapabilityDO> implements AiCapabilityService {
    /** 第一阶段允许绑定的资源类型集合，HTTP 和 MCP 类型先预留给后续阶段。 */
    private static final Set<String> ALLOWED_RESOURCE_TYPES = Set.of(
            AiCapabilityTypeConstants.SKILL,
            AiCapabilityTypeConstants.HTTP_TOOL,
            AiCapabilityTypeConstants.MCP_SERVER,
            AiCapabilityTypeConstants.MCP_TOOL);

    private final AiCapabilityMapper capabilityMapper;
    private final AiCapabilityResourceRelMapper resourceRelMapper;
    private final AiInstalledSkillMapper installedSkillMapper;
    private final AiMcpServerMapper mcpServerMapper;
    private final AiMcpToolMapper mcpToolMapper;
    private final TagApi tagApi;

    /** 创建能力。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createCapability(AdminAiCapabilityCreateReqVO req) {
        validateCreateOrUpdate(req.getKey(), null, req.getRiskLevel());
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
        validateCreateOrUpdate(req.getKey(), req.getId(), req.getRiskLevel());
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
                req.getKeyword(), req.getRiskLevel(), req.getStatus());
        List<AdminAiCapabilityRespVO> list = AiCapabilityConvert.INSTANCE.toRespVOList(page.getRecords());
        list.forEach(this::fillCapabilityTags);
        return new PageResult<>(list, page.getTotal());
    }

    /** 查询能力已绑定资源。 */
    @Override
    public List<AdminAiCapabilityResourceRelRespVO> listCapabilityResources(Long capabilityId) {
        validateCapabilityExists(capabilityId);
        return resourceRelMapper.selectByCapabilityId(capabilityId).stream()
                .map(this::resourceRelResp)
                .toList();
    }

    /** 实时绑定能力资源。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindCapabilityResource(AdminAiCapabilityResourceBindReqVO req) {
        validateCapabilityExists(req.getCapabilityId());
        validateResourceExists(req.getResourceType(), req.getResourceId());
        rejectChildToolWhenServerBound(req);
        clearChildToolRelationsWhenBindingServer(req);
        if (resourceRelMapper.selectOne(req.getCapabilityId(), req.getResourceType(), req.getResourceId()).isPresent()) {
            return;
        }
        resourceRelMapper.insert(newResourceRel(req));
    }

    /** 实时解绑能力资源。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindCapabilityResource(AdminAiCapabilityResourceUnbindReqVO req) {
        validateCapabilityExists(req.getCapabilityId());
        validateAllowedResourceType(req.getResourceType());
        resourceRelMapper.deleteByResource(req.getCapabilityId(), req.getResourceType(), req.getResourceId());
    }

    /** 更新能力资源排序。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCapabilityResourcePriorities(AdminAiCapabilityResourcePriorityReqVO req) {
        validateCapabilityExists(req.getCapabilityId());
        if (!AiCapabilityTypeConstants.SKILL.equals(req.getResourceType())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "第一版只支持 Skill 排序");
        }
        req.getItems().forEach(item -> updatePriority(req, item));
    }

    private AiCapabilityResourceRelDO newResourceRel(AdminAiCapabilityResourceBindReqVO req) {
        AiCapabilityResourceRelDO rel = new AiCapabilityResourceRelDO();
        rel.setCapabilityId(req.getCapabilityId());
        rel.setResourceType(req.getResourceType());
        rel.setResourceId(req.getResourceId());
        rel.setPriority(nextPriority(req.getCapabilityId(), req.getResourceType()));
        rel.setRequired(false);
        return rel;
    }

    private void updatePriority(
            AdminAiCapabilityResourcePriorityReqVO req,
            AdminAiCapabilityResourcePriorityReqVO.ResourcePriorityItem item) {
        AiCapabilityResourceRelDO rel = resourceRelMapper
                .selectOne(req.getCapabilityId(), req.getResourceType(), item.getResourceId())
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.BAD_REQUEST, "能力资源关系不存在"));
        rel.setPriority(item.getPriority());
        resourceRelMapper.updateById(rel);
    }

    private void validateCreateOrUpdate(String key, Long selfId, String riskLevel) {
        validateKeyUnique(key, selfId);
        validateAllowed(allRiskLevels(), riskLevel, "风险等级不合法");
    }

    private void validateResourceExists(String resourceType, Long resourceId) {
        validateAllowedResourceType(resourceType);
        if (AiCapabilityTypeConstants.SKILL.equals(resourceType) && installedSkillMapper.selectById(resourceId) != null) {
            return;
        }
        if (AiCapabilityTypeConstants.MCP_SERVER.equals(resourceType) && mcpServerMapper.selectById(resourceId) != null) {
            return;
        }
        if (AiCapabilityTypeConstants.MCP_TOOL.equals(resourceType) && mcpToolMapper.selectById(resourceId) != null) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "能力资源不存在");
    }

    private void clearChildToolRelationsWhenBindingServer(AdminAiCapabilityResourceBindReqVO req) {
        if (!AiCapabilityTypeConstants.MCP_SERVER.equals(req.getResourceType())) {
            return;
        }
        mcpToolMapper.selectByServerId(req.getResourceId()).forEach(tool ->
                resourceRelMapper.deleteByResource(req.getCapabilityId(), AiCapabilityTypeConstants.MCP_TOOL, tool.getId()));
    }

    private void rejectChildToolWhenServerBound(AdminAiCapabilityResourceBindReqVO req) {
        if (!AiCapabilityTypeConstants.MCP_TOOL.equals(req.getResourceType())) {
            return;
        }
        AiMcpToolDO tool = mcpToolMapper.selectById(req.getResourceId());
        resourceRelMapper.selectOne(req.getCapabilityId(), AiCapabilityTypeConstants.MCP_SERVER, tool.getServerId())
                .ifPresent(rel -> {
                    throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "已授权整个 MCP Server，不能重复绑定子工具");
                });
    }

    private void validateAllowedResourceType(String resourceType) {
        validateAllowed(ALLOWED_RESOURCE_TYPES, resourceType, "能力资源类型不合法");
    }

    private int nextPriority(Long capabilityId, String resourceType) {
        return resourceRelMapper.selectByCapabilityIdAndType(capabilityId, resourceType).stream()
                .map(AiCapabilityResourceRelDO::getPriority)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .map(priority -> priority + 1)
                .orElse(0);
    }

    private AdminAiCapabilityResourceRelRespVO resourceRelResp(AiCapabilityResourceRelDO rel) {
        AdminAiCapabilityResourceRelRespVO resp = new AdminAiCapabilityResourceRelRespVO();
        resp.setResourceType(rel.getResourceType());
        resp.setResourceId(rel.getResourceId());
        resp.setPriority(rel.getPriority());
        resp.setRequired(rel.getRequired());
        resp.setBindingConfigJson(rel.getBindingConfigJson());
        return resp;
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
