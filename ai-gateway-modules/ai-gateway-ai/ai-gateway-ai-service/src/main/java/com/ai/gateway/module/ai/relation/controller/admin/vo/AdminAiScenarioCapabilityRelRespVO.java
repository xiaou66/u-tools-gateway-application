package com.ai.gateway.module.ai.relation.controller.admin.vo;

import lombok.Data;

/**
 * 场景能力关系响应，用于管理台恢复已勾选能力和关系排序优先级。
 */
@Data
public class AdminAiScenarioCapabilityRelRespVO {
    /**
     * 已绑定的能力 ID。
     */
    private Long capabilityId;

    /**
     * 场景内能力排序优先级，数值越小越靠前。
     */
    private Integer priority;
}
