package com.ai.gateway.module.system.user.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 用户启停请求。 */
@Data
public class SystemUserUpdateStatusReqVO {
    /** 目标用户 ID。 */
    @NotNull(message = "用户 ID 不能为空")
    private Long id;
    /** 新启用状态。 */
    @NotNull(message = "用户状态不能为空")
    private Boolean enabled;
}
