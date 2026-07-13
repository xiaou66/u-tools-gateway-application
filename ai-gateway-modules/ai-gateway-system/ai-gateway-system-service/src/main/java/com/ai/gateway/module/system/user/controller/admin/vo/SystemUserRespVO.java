package com.ai.gateway.module.system.user.controller.admin.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 用户管理非敏感详情响应。 */
@Data
public class SystemUserRespVO {
    /** 用户 ID。 */
    private Long id;
    /** 稳定用户名。 */
    private String username;
    /** 展示名称。 */
    private String displayName;
    /** 是否启用。 */
    private Boolean enabled;
    /** 是否要求改密。 */
    private Boolean mustChangePassword;
    /** 授权版本。 */
    private Integer authorizationVersion;
    /** 角色 ID 集合。 */
    private List<Long> roleIds;
    /** 最近登录时间。 */
    private LocalDateTime lastLoginTime;
    /** 创建时间。 */
    private LocalDateTime createTime;
}
