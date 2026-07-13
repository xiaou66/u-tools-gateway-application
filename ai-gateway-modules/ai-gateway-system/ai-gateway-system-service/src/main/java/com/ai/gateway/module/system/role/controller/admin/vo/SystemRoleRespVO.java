package com.ai.gateway.module.system.role.controller.admin.vo;

import lombok.Data;

import java.util.List;

/** 角色详情响应，包含并发版本及关联统计。 */
@Data
public class SystemRoleRespVO {
    /** 角色 ID。 */
    private Long id;
    /** 稳定编码。 */
    private String code;
    /** 中文名称。 */
    private String name;
    /** 职责说明。 */
    private String description;
    /** 是否启用。 */
    private Boolean enabled;
    /** 是否内置。 */
    private Boolean builtIn;
    /** 授权版本。 */
    private Integer authorizationVersion;
    /** 权限 ID 集合。 */
    private List<Long> permissionIds;
    /** 关联用户数。 */
    private Long userCount;
    /** 权限数量。 */
    private Integer permissionCount;
}
