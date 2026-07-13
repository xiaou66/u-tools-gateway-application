package com.ai.gateway.module.system.user.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 用户资料更新请求，刻意不包含用户名。 */
@Data
public class SystemUserUpdateReqVO {
    /** 目标用户 ID。 */
    @NotNull(message = "用户 ID 不能为空")
    private Long id;
    /** 新展示名称。 */
    @NotBlank(message = "显示名称不能为空")
    private String displayName;
}
