package com.ai.gateway.module.system.permission.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统权限实体，保存与代码校验点一一对应的只读权限目录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("system_permission")
public class SystemPermissionDO extends BaseDO {
    /** 权限主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 稳定英文权限码。 */
    private String code;
    /** 面向管理员的中文名称。 */
    private String name;
    /** 权限边界的中文说明。 */
    private String description;
    /** 权限所属业务领域。 */
    private String domain;
    /** 权限控制的资源。 */
    private String resource;
    /** 权限允许的动作。 */
    private String action;
    /** 权限目录内的稳定展示顺序。 */
    private Integer displayOrder;
}
