package com.ai.gateway.module.system.permission.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色权限关系实体，权限只允许经角色授予而不直接绑定用户。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("system_role_permission")
public class SystemRolePermissionDO extends BaseDO {
    /** 关系主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 角色 ID。 */
    private Long roleId;
    /** 权限 ID。 */
    private Long permissionId;
}
