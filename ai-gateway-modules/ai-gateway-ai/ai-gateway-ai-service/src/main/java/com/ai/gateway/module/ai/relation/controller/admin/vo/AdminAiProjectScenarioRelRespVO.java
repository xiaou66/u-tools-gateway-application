package com.ai.gateway.module.ai.relation.controller.admin.vo;

import lombok.Data;

/**
 * 项目场景关系响应，用于管理台在关系选择抽屉中恢复已勾选状态。
 */
@Data
public class AdminAiProjectScenarioRelRespVO {
    /**
     * 已绑定的场景 ID。
     */
    private Long scenarioId;
}
