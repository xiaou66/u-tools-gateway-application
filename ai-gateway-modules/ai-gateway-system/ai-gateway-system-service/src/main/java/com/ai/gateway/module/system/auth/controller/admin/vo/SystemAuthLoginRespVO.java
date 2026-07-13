package com.ai.gateway.module.system.auth.controller.admin.vo;

import lombok.Data;
import lombok.ToString;

import java.util.List;

/**
 * 登录与当前身份公共响应，前端据此恢复身份和呈现授权入口。
 */
@Data
public class SystemAuthLoginRespVO {
    /** 当前 Token；查询 me 时为空。 */
    @ToString.Exclude
    private String token;
    /** 当前用户摘要。 */
    private SystemAuthUserVO user;
    /** 当前启用角色编码。 */
    private List<String> roles;
    /** 当前数据库权限并集。 */
    private List<String> permissions;
    /** 是否仍处于首次或重置密码限制态。 */
    private Boolean mustChangePassword;
}
