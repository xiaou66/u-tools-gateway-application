package com.ai.gateway.module.system.user.controller.admin.vo;

import lombok.Data;
import lombok.ToString;

/**
 * 用户创建与重置密码的一次性结果，临时密码不进入持久化响应缓存。
 */
@Data
public class SystemUserCreateRespVO {
    /** 用户 ID。 */
    private Long id;
    /** 仅本次响应展示的临时密码。 */
    @ToString.Exclude
    private String temporaryPassword;
}
