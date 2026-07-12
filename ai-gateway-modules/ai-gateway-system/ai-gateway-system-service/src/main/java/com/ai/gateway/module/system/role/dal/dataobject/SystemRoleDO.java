package com.ai.gateway.module.system.role.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统角色实体，表示可管理的权限集合及其并发修改版本。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("system_role")
public class SystemRoleDO extends BaseDO {
    /** 角色主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 创建后不可修改的稳定角色编码。 */
    private String code;
    /** 用于忽略大小写唯一性与查询的规范化编码。 */
    private String normalizedCode;
    /** 角色中文名称。 */
    private String name;
    /** 角色职责说明。 */
    private String description;
    /** 角色是否参与权限计算。 */
    private Boolean enabled;
    /** 是否为系统不可删除的内置角色。 */
    private Boolean builtIn;
    /** 角色权限变更的乐观锁版本。 */
    private Integer authorizationVersion;
    /** 创建角色的操作者 ID，迁移预置角色允许为空。 */
    private Long creatorId;
    /** 最近更新角色的操作者 ID，迁移预置角色允许为空。 */
    private Long updaterId;
}
