package com.ai.gateway.module.system.auth.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.ToString;

/**
 * 当前用户改密请求，要求旧密码二次确认身份。
 */
@Data
public class SystemChangePasswordReqVO {
    /** 当前密码。 */
    @NotBlank(message = "当前密码不能为空")
    @ToString.Exclude
    private String currentPassword;
    /** 新密码，由服务执行完整策略校验。 */
    @NotBlank(message = "新密码不能为空")
    @ToString.Exclude
    private String newPassword;
}
