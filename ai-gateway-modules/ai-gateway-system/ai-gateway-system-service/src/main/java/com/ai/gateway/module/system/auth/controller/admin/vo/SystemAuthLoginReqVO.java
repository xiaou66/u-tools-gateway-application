package com.ai.gateway.module.system.auth.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.ToString;

/**
 * 控制台登录请求，只承载用户名和明文密码且不得被日志序列化。
 */
@Data
public class SystemAuthLoginReqVO {
    /** 用户名，匹配时忽略首尾空白与大小写。 */
    @NotBlank(message = "用户名不能为空")
    private String username;
    /** 登录密码。 */
    @NotBlank(message = "密码不能为空")
    @ToString.Exclude
    private String password;
}
