package com.ai.gateway.module.system.role.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 角色展示资料更新请求，刻意不包含稳定编码。 */
@Data
public class SystemRoleUpdateReqVO {
    /** 角色 ID。 */
    @NotNull private Long id;
    /** 中文名称。 */
    @NotBlank private String name;
    /** 职责说明。 */
    private String description;
}
