package com.ai.gateway.module.ai.relation.service;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.module.ai.capability.dal.mapper.AiCapabilityMapper;
import com.ai.gateway.module.ai.project.dal.mapper.AiProjectMapper;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioBindReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioRelRespVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioSyncReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilityBindReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilityRelRespVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilitySyncReqVO;
import com.ai.gateway.module.ai.relation.dal.dataobject.AiProjectScenarioRelDO;
import com.ai.gateway.module.ai.relation.dal.dataobject.AiScenarioCapabilityRelDO;
import com.ai.gateway.module.ai.relation.dal.mapper.AiProjectScenarioRelMapper;
import com.ai.gateway.module.ai.relation.dal.mapper.AiScenarioCapabilityRelMapper;
import com.ai.gateway.module.ai.scenario.dal.mapper.AiScenarioMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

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
     * 查询项目已绑定场景关系，供管理台恢复抽屉勾选状态。
     *
     * @param projectId 项目 ID
     * @return 项目场景关系列表
     */
    @Override
    public List<AdminAiProjectScenarioRelRespVO> listProjectScenarioRels(Long projectId) {
        validateProjectExists(projectId);
        return projectScenarioRelMapper.selectByProjectId(projectId).stream()
                .map(this::toProjectScenarioRelResp)
                .toList();
    }

    /**
     * 按差异保存项目场景关系，避免全量替换误清空项目可用场景。
     *
     * @param req 差异保存请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncProjectScenarios(AdminAiProjectScenarioSyncReqVO req) {
        validateProjectExists(req.getProjectId());
        safeList(req.getAddScenarioIds()).forEach(scenarioId -> {
            AdminAiProjectScenarioBindReqVO bindReq = new AdminAiProjectScenarioBindReqVO();
            bindReq.setProjectId(req.getProjectId());
            bindReq.setScenarioId(scenarioId);
            bindProjectScenario(bindReq);
        });
        safeList(req.getRemoveScenarioIds()).forEach(scenarioId -> unbindProjectScenario(req.getProjectId(), scenarioId));
    }

    /**
     * 查询场景已绑定能力关系，返回 priority 以支持抽屉内批量调整排序。
     *
     * @param scenarioId 场景 ID
     * @return 场景能力关系列表
     */
    @Override
    public List<AdminAiScenarioCapabilityRelRespVO> listScenarioCapabilityRels(Long scenarioId) {
        validateScenarioExists(scenarioId);
        return scenarioCapabilityRelMapper.selectByScenarioId(scenarioId).stream()
                .map(this::toScenarioCapabilityRelResp)
                .toList();
    }

    /**
     * 按差异保存场景能力关系，一次提交新增、移除和 priority 更新。
     *
     * @param req 差异保存请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncScenarioCapabilities(AdminAiScenarioCapabilitySyncReqVO req) {
        validateScenarioExists(req.getScenarioId());
        safeList(req.getAddCapabilities()).forEach(item -> bindScenarioCapability(toScenarioCapabilityBindReq(req.getScenarioId(), item)));
        safeList(req.getRemoveCapabilityIds()).forEach(capabilityId -> unbindScenarioCapability(req.getScenarioId(), capabilityId));
        safeList(req.getUpdatePriorities()).forEach(item -> updateScenarioCapabilityPriority(req.getScenarioId(), item));
    }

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
        rel.setPriority(defaultPriority(req.getPriority()));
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

    private AdminAiProjectScenarioRelRespVO toProjectScenarioRelResp(AiProjectScenarioRelDO rel) {
        AdminAiProjectScenarioRelRespVO resp = new AdminAiProjectScenarioRelRespVO();
        resp.setScenarioId(rel.getScenarioId());
        return resp;
    }

    private AdminAiScenarioCapabilityRelRespVO toScenarioCapabilityRelResp(AiScenarioCapabilityRelDO rel) {
        AdminAiScenarioCapabilityRelRespVO resp = new AdminAiScenarioCapabilityRelRespVO();
        resp.setCapabilityId(rel.getCapabilityId());
        resp.setPriority(rel.getPriority());
        return resp;
    }

    private AdminAiScenarioCapabilityBindReqVO toScenarioCapabilityBindReq(
            Long scenarioId,
            AdminAiScenarioCapabilitySyncReqVO.CapabilityPriorityItem item) {
        AdminAiScenarioCapabilityBindReqVO req = new AdminAiScenarioCapabilityBindReqVO();
        req.setScenarioId(scenarioId);
        req.setCapabilityId(item.getCapabilityId());
        req.setPriority(item.getPriority());
        return req;
    }

    private void updateScenarioCapabilityPriority(
            Long scenarioId,
            AdminAiScenarioCapabilitySyncReqVO.CapabilityPriorityItem item) {
        if (scenarioCapabilityRelMapper.selectByUnique(scenarioId, item.getCapabilityId()).isEmpty()) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "场景能力关系不存在，请刷新后重试");
        }
        int updated = scenarioCapabilityRelMapper.updatePriorityByUnique(
                scenarioId, item.getCapabilityId(), defaultPriority(item.getPriority()));
        if (updated == 0) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "场景能力关系不存在，请刷新后重试");
        }
    }

    private Integer defaultPriority(Integer priority) {
        return priority == null ? DEFAULT_PRIORITY : priority;
    }

    private <T> List<T> safeList(List<T> list) {
        return list == null ? Collections.emptyList() : list;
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
