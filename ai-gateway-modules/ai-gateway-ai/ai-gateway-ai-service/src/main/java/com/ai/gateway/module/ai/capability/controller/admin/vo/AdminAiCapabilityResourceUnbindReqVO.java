package com.ai.gateway.module.ai.capability.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 后台能力资源解绑请求，实时保存单个资源取消勾选动作。
 */
@Data
public class AdminAiCapabilityResourceUnbindReqVO {
    /** 能力 ID。 */
    @NotNull(message = "能力 ID 不能为空")
    private Long capabilityId;
    /** 资源类型。 */
    @NotBlank(message = "资源类型不能为空")
    private String resourceType;
    /** 资源 ID。 */
    @NotNull(message = "资源 ID 不能为空")
    private Long resourceId;
}
