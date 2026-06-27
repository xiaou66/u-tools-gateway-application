package com.ai.gateway.module.ai.capability.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台能力更新请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminAiCapabilityUpdateReqVO extends AdminAiCapabilityCreateReqVO {
    /** 能力 ID。 */
    @NotNull(message = "能力 ID 不能为空")
    private Long id;
}
