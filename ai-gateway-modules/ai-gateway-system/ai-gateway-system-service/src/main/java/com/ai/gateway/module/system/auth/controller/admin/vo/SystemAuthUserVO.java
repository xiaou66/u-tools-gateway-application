package com.ai.gateway.module.system.auth.controller.admin.vo;

import lombok.Data;

/**
 * 当前控制台用户的非敏感身份摘要。
 */
@Data
public class SystemAuthUserVO {
    /** 用户 ID。 */
    private Long id;
    /** 稳定用户名。 */
    private String username;
    /** 展示名称。 */
    private String displayName;
}
