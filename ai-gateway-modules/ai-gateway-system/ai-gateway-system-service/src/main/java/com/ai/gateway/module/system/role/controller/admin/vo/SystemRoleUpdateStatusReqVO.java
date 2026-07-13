package com.ai.gateway.module.system.role.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 角色启停请求。 */
@Data
public class SystemRoleUpdateStatusReqVO {
    /** 角色 ID。 */
    @NotNull private Long id;
    /** 新启用状态。 */
    @NotNull private Boolean enabled;
}
