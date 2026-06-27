package com.ai.gateway.module.ai.relation.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 项目场景绑定请求，表示某个项目显式启用一个可选场景。
 */
@Data
public class AdminAiProjectScenarioBindReqVO {
    /**
     * 项目 ID，用于限定场景在具体项目下可用。
     */
    @NotNull(message = "项目 ID 不能为空")
    private Long projectId;

    /**
     * 场景 ID，指向可复用的全局场景配置。
     */
    @NotNull(message = "场景 ID 不能为空")
    private Long scenarioId;
}
