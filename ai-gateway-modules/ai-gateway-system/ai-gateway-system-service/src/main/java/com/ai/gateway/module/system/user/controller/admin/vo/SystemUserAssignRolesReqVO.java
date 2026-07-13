package com.ai.gateway.module.system.user.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.ToString;

import java.util.List;

/**
 * 用户角色集合替换请求，版本号用于拒绝并发覆盖。
 */
@Data
public class SystemUserAssignRolesReqVO {
    /** 目标用户 ID。 */
    @NotNull(message = "用户 ID 不能为空")
    private Long id;
    /** 客户端读取到的授权版本。 */
    @NotNull(message = "授权版本不能为空")
    private Integer authorizationVersion;
    /** 完整目标角色 ID 集合。 */
    @NotNull(message = "角色集合不能为空")
    private List<Long> roleIds;
    /** 涉及超级管理员变更时的当前操作者密码。 */
    @ToString.Exclude
    private String currentPassword;
}
