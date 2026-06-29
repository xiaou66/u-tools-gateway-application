package com.ai.gateway.module.ai.relation.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 场景能力 priority 单项更新请求。
 *
 * 实时保存抽屉每次只提交一个关系字段变更，因此该请求只承载定位关系所需的
 * 场景 ID、能力 ID 和新的 priority，避免继续依赖批量差异保存模型。
 */
@Data
public class AdminAiScenarioCapabilityPriorityReqVO {
    /**
     * 场景 ID，用于定位需要调整的绑定关系。
     */
    @NotNull(message = "场景 ID 不能为空")
    private Long scenarioId;

    /**
     * 能力 ID，用于定位需要调整的绑定关系。
     */
    @NotNull(message = "能力 ID 不能为空")
    private Long capabilityId;

    /**
     * 场景内能力排序优先级。
     */
    @NotNull(message = "优先级不能为空")
    private Integer priority;
}
