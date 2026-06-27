package com.ai.gateway.module.ai.relation.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 场景能力绑定请求，定义某个场景下默认返回哪些能力以及排序优先级。
 */
@Data
public class AdminAiScenarioCapabilityBindReqVO {
    /**
     * 场景 ID，能力会被挂载到该任务场景下。
     */
    @NotNull(message = "场景 ID 不能为空")
    private Long scenarioId;

    /**
     * 能力 ID，指向统一能力索引。
     */
    @NotNull(message = "能力 ID 不能为空")
    private Long capabilityId;

    /**
     * 排序优先级，数值越小越靠前；为空时使用服务默认值。
     */
    private Integer priority;
}
