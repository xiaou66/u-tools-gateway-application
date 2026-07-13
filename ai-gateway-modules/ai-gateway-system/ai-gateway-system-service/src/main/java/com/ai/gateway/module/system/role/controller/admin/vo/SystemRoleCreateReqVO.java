package com.ai.gateway.module.system.role.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 自定义角色创建请求。 */
@Data
public class SystemRoleCreateReqVO {
    /** 创建后不可修改的稳定编码。 */
    @NotBlank private String code;
    /** 中文角色名称。 */
    @NotBlank private String name;
    /** 职责说明。 */
    private String description;
    /** 初始启用状态。 */
    @NotNull private Boolean enabled;
}
