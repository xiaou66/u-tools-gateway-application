package com.ai.gateway.module.system.permission.controller.admin.vo;

import lombok.Data;

/** 只读权限目录项，展示字段与稳定英文权限码同时返回。 */
@Data
public class SystemPermissionRespVO {
    /** 权限 ID。 */
    private Long id;
    /** 稳定英文权限码。 */
    private String code;
    /** 中文名称。 */
    private String name;
    /** 中文说明。 */
    private String description;
    /** 领域。 */
    private String domain;
    /** 资源。 */
    private String resource;
    /** 动作。 */
    private String action;
    /** 展示顺序。 */
    private Integer displayOrder;
}
