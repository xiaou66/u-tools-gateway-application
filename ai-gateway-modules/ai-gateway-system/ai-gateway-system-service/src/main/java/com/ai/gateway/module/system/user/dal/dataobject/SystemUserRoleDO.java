package com.ai.gateway.module.system.user.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户角色关系实体，用户最终权限由其全部启用角色共同贡献。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("system_user_role")
public class SystemUserRoleDO extends BaseDO {
    /** 关系主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 用户 ID。 */
    private Long userId;
    /** 角色 ID。 */
    private Long roleId;
}
