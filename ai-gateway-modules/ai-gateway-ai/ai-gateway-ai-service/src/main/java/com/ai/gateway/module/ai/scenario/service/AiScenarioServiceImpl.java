package com.ai.gateway.module.ai.scenario.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.api.constants.AiModuleConstants;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioCreateReqVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioPageReqVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioRespVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioUpdateReqVO;
import com.ai.gateway.module.ai.scenario.convert.AiScenarioConvert;
import com.ai.gateway.module.ai.scenario.dal.dataobject.AiScenarioDO;
import com.ai.gateway.module.ai.scenario.dal.mapper.AiScenarioMapper;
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
 * AI 场景服务实现，维护任务场景配置和标签联动。
 */
@Service
@RequiredArgsConstructor
public class AiScenarioServiceImpl extends ServiceImpl<AiScenarioMapper, AiScenarioDO> implements AiScenarioService {
    private final AiScenarioMapper scenarioMapper;
    private final TagApi tagApi;

    /** 创建场景并保存标签。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createScenario(AdminAiScenarioCreateReqVO req) {
        validateKeyUnique(req.getKey(), null);
        AiScenarioDO scenario = AiScenarioConvert.INSTANCE.toDO(req);
        scenario.setStatus(CommonStatusEnum.ENABLE.getStatus());
        scenarioMapper.insert(scenario);
        replaceScenarioTags(scenario.getId(), req.getTagNames(), req.getTechStackNames());
        return scenario.getId();
    }

    /** 更新场景并替换标签。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateScenario(AdminAiScenarioUpdateReqVO req) {
        validateScenarioExists(req.getId());
        validateKeyUnique(req.getKey(), req.getId());
        scenarioMapper.updateById(AiScenarioConvert.INSTANCE.toDO(req));
        replaceScenarioTags(req.getId(), req.getTagNames(), req.getTechStackNames());
    }

    /** 更新场景状态。 */
    @Override
    public void updateScenarioStatus(AdminAiUpdateStatusReqVO req) {
        validateStatus(req.getStatus());
        validateScenarioExists(req.getId());
        AiScenarioDO scenario = new AiScenarioDO();
        scenario.setId(req.getId());
        scenario.setStatus(req.getStatus());
        scenarioMapper.updateById(scenario);
    }

    /** 获取场景详情。 */
    @Override
    public AdminAiScenarioRespVO getScenario(Long id) {
        AdminAiScenarioRespVO resp = AiScenarioConvert.INSTANCE.toRespVO(validateScenarioExists(id));
        fillScenarioTags(resp);
        return resp;
    }

    /** 分页查询场景。 */
    @Override
    public PageResult<AdminAiScenarioRespVO> pageScenarios(AdminAiScenarioPageReqVO req) {
        Page<AiScenarioDO> page = scenarioMapper.selectPage(
                new Page<>(req.getPageNo(), req.getPageSize()), req.getKeyword(), req.getStatus());
        List<AdminAiScenarioRespVO> list = AiScenarioConvert.INSTANCE.toRespVOList(page.getRecords());
        list.forEach(this::fillScenarioTags);
        return new PageResult<>(list, page.getTotal());
    }

    private void replaceScenarioTags(Long scenarioId, List<String> tagNames, List<String> techStackNames) {
        replaceTags(scenarioId, SystemTagConstants.PURPOSE_GENERAL, tagNames);
        replaceTags(scenarioId, SystemTagConstants.PURPOSE_TECH_STACK, techStackNames);
    }

    private void replaceTags(Long scenarioId, String purpose, List<String> tagNames) {
        TagReplaceReqDTO req = new TagReplaceReqDTO();
        req.setModule(AiModuleConstants.TAG_MODULE_SCENARIO);
        req.setPurpose(purpose);
        req.setRefId(scenarioId);
        req.setTagNames(tagNames);
        tagApi.replaceTags(req);
    }

    private void fillScenarioTags(AdminAiScenarioRespVO resp) {
        resp.setTagNames(listTagNames(resp.getId(), SystemTagConstants.PURPOSE_GENERAL));
        resp.setTechStackNames(listTagNames(resp.getId(), SystemTagConstants.PURPOSE_TECH_STACK));
    }

    private List<String> listTagNames(Long scenarioId, String purpose) {
        TagListReqDTO req = new TagListReqDTO();
        req.setModule(AiModuleConstants.TAG_MODULE_SCENARIO);
        req.setPurpose(purpose);
        req.setRefId(scenarioId);
        return tagApi.listTags(req).stream().map(tag -> tag.getName()).toList();
    }

    private AiScenarioDO validateScenarioExists(Long id) {
        AiScenarioDO scenario = scenarioMapper.selectById(id);
        if (scenario == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "场景不存在");
        }
        return scenario;
    }

    private void validateKeyUnique(String key, Long selfId) {
        scenarioMapper.selectByKey(key)
                .filter(scenario -> !scenario.getId().equals(selfId))
                .ifPresent(scenario -> {
                    throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "场景标识已存在");
                });
    }

    private void validateStatus(Integer status) {
        if (CommonStatusEnum.isEnable(status) || CommonStatusEnum.isDisable(status)) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "场景状态不合法");
    }
}
