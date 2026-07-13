package com.ai.gateway.module.system.audit.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.ToString;

/** 清空系统审计的高风险二次认证请求。 */
@Data
public class SystemAuditClearReqVO {
    /** 当前超级管理员密码。 */
    @NotBlank(message = "当前密码不能为空")
    @ToString.Exclude
    private String currentPassword;
}
