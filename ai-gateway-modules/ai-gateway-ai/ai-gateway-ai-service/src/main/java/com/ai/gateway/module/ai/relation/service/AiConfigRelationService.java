package com.ai.gateway.module.ai.relation.service;

import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioBindReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilityBindReqVO;

/**
 * AI 配置关系服务，集中维护 Project-Scenario 与 Scenario-Capability 两类绑定关系。
 */
public interface AiConfigRelationService {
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
