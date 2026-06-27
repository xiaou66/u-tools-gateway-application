package com.ai.gateway.module.ai.relation.service;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityMapper;
import com.ai.gateway.module.ai.project.dal.mapper.AiProjectMapper;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioBindReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilityBindReqVO;
import com.ai.gateway.module.ai.relation.dal.dataobject.AiProjectScenarioRelDO;
import com.ai.gateway.module.ai.relation.dal.dataobject.AiScenarioCapabilityRelDO;
import com.ai.gateway.module.ai.relation.dal.mapper.AiProjectScenarioRelMapper;
import com.ai.gateway.module.ai.relation.dal.mapper.AiScenarioCapabilityRelMapper;
import com.ai.gateway.module.ai.scenario.dal.mapper.AiScenarioMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * AI 配置关系服务实现，提供幂等绑定语义以适配后台重复提交和页面状态重放。
 */
@Service
@RequiredArgsConstructor
public class AiConfigRelationServiceImpl implements AiConfigRelationService {
    private static final int DEFAULT_PRIORITY = 0;

    private final AiProjectMapper projectMapper;
    private final AiScenarioMapper scenarioMapper;
    private final AiCapabilityMapper capabilityMapper;
    private final AiProjectScenarioRelMapper projectScenarioRelMapper;
    private final AiScenarioCapabilityRelMapper scenarioCapabilityRelMapper;

    /**
     * 绑定项目和场景，已存在时直接返回，避免重复插入触发唯一约束。
     *
     * @param req 项目场景绑定请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindProjectScenario(AdminAiProjectScenarioBindReqVO req) {
        validateProjectExists(req.getProjectId());
        validateScenarioExists(req.getScenarioId());
        if (projectScenarioRelMapper.selectByUnique(req.getProjectId(), req.getScenarioId()).isPresent()) {
            return;
        }
        AiProjectScenarioRelDO rel = new AiProjectScenarioRelDO();
        rel.setProjectId(req.getProjectId());
        rel.setScenarioId(req.getScenarioId());
        projectScenarioRelMapper.insert(rel);
    }

    /**
     * 解绑项目和场景，关系不存在时不报错，保证后台重复提交具备幂等性。
     *
     * @param projectId 项目 ID
     * @param scenarioId 场景 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindProjectScenario(Long projectId, Long scenarioId) {
        if (projectScenarioRelMapper.selectByUnique(projectId, scenarioId).isEmpty()) {
            return;
        }
        projectScenarioRelMapper.deleteByUnique(projectId, scenarioId);
    }

    /**
     * 绑定场景和能力，首次绑定时保存排序优先级，重复绑定不覆盖既有配置。
     *
     * @param req 场景能力绑定请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindScenarioCapability(AdminAiScenarioCapabilityBindReqVO req) {
        validateScenarioExists(req.getScenarioId());
        validateCapabilityExists(req.getCapabilityId());
        if (scenarioCapabilityRelMapper.selectByUnique(req.getScenarioId(), req.getCapabilityId()).isPresent()) {
            return;
        }
        AiScenarioCapabilityRelDO rel = new AiScenarioCapabilityRelDO();
        rel.setScenarioId(req.getScenarioId());
        rel.setCapabilityId(req.getCapabilityId());
        rel.setPriority(req.getPriority() == null ? DEFAULT_PRIORITY : req.getPriority());
        scenarioCapabilityRelMapper.insert(rel);
    }

    /**
     * 解绑场景和能力，关系不存在时不报错，避免页面重复操作破坏配置流程。
     *
     * @param scenarioId 场景 ID
     * @param capabilityId 能力 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindScenarioCapability(Long scenarioId, Long capabilityId) {
        if (scenarioCapabilityRelMapper.selectByUnique(scenarioId, capabilityId).isEmpty()) {
            return;
        }
        scenarioCapabilityRelMapper.deleteByUnique(scenarioId, capabilityId);
    }

    private void validateProjectExists(Long projectId) {
        if (projectMapper.selectById(projectId) != null) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "项目不存在");
    }

    private void validateScenarioExists(Long scenarioId) {
        if (scenarioMapper.selectById(scenarioId) != null) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "场景不存在");
    }

    private void validateCapabilityExists(Long capabilityId) {
        if (capabilityMapper.selectById(capabilityId) != null) {
            return;
        }
        throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "能力不存在");
    }
}
