package com.ai.gateway.module.ai.scenario.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台场景更新请求，使用 body 携带 ID。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminAiScenarioUpdateReqVO extends AdminAiScenarioCreateReqVO {
    /** 场景 ID。 */
    @NotNull(message = "场景 ID 不能为空")
    private Long id;
}
