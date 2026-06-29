package com.ai.gateway.module.ai.relation.service;

import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioBindReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioRelRespVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioSyncReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilityBindReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilityPriorityReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilityRelRespVO;

import java.util.List;

/**
 * AI 配置关系服务，集中维护 Project-Scenario 与 Scenario-Capability 两类绑定关系。
 */
public interface AiConfigRelationService {
    /**
     * 查询项目已绑定的场景关系，不过滤禁用场景，保证管理台可以清理历史关系。
     *
     * @param projectId 项目 ID
     * @return 已绑定场景关系列表
     */
    List<AdminAiProjectScenarioRelRespVO> listProjectScenarioRels(Long projectId);

    /**
     * 按差异保存项目场景关系，新增和移除在同一事务中完成。
     *
     * @param req 差异保存请求
     */
    void syncProjectScenarios(AdminAiProjectScenarioSyncReqVO req);

    /**
     * 查询场景已绑定的能力关系，不过滤禁用能力，保证管理台可以维护完整关系。
     *
     * @param scenarioId 场景 ID
     * @return 已绑定能力关系列表
     */
    List<AdminAiScenarioCapabilityRelRespVO> listScenarioCapabilityRels(Long scenarioId);

    /**
     * 单项更新场景能力关系 priority。
     *
     * @param req priority 更新请求
     */
    void updateScenarioCapabilityPriority(AdminAiScenarioCapabilityPriorityReqVO req);

    /**
     * 绑定项目和场景，重复绑定按成功处理。
     *
     * @param req 项目场景绑定请求
     */
    void bindProjectScenario(AdminAiProjectScenarioBindReqVO req);

    /**
     * 解绑项目和场景，关系不存在时按成功处理。
     *
     * @param projectId 项目 ID
     * @param scenarioId 场景 ID
     */
    void unbindProjectScenario(Long projectId, Long scenarioId);

    /**
     * 绑定场景和能力，重复绑定按成功处理。
     *
     * @param req 场景能力绑定请求
     */
    void bindScenarioCapability(AdminAiScenarioCapabilityBindReqVO req);

    /**
     * 解绑场景和能力，关系不存在时按成功处理。
     *
     * @param scenarioId 场景 ID
     * @param capabilityId 能力 ID
     */
    void unbindScenarioCapability(Long scenarioId, Long capabilityId);
}
