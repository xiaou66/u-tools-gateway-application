package com.ai.gateway.module.system.role.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/** 角色权限集合乐观锁替换请求。 */
@Data
public class SystemRoleSyncPermissionsReqVO {
    /** 角色 ID。 */
    @NotNull private Long id;
    /** 客户端读取到的授权版本。 */
    @NotNull private Integer authorizationVersion;
    /** 完整目标权限 ID 集合。 */
    @NotNull private List<Long> permissionIds;
}
