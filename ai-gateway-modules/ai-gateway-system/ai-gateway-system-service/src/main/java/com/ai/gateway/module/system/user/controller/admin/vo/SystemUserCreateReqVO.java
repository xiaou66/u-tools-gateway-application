package com.ai.gateway.module.system.user.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.ToString;

import java.util.List;

/**
 * 用户创建请求，角色集合允许为空但必须显式传递。
 */
@Data
public class SystemUserCreateReqVO {
    /** 创建后不可修改的用户名。 */
    @NotBlank(message = "用户名不能为空")
    private String username;
    /** 用户展示名称。 */
    @NotBlank(message = "显示名称不能为空")
    private String displayName;
    /** 初始启用状态。 */
    @NotNull(message = "用户状态不能为空")
    private Boolean enabled;
    /** 初始角色 ID 集合。 */
    @NotNull(message = "角色集合不能为空")
    private List<Long> roleIds;
    /** 创建时授予超级管理员角色所需的当前操作者密码。 */
    @ToString.Exclude
    private String currentPassword;
}
