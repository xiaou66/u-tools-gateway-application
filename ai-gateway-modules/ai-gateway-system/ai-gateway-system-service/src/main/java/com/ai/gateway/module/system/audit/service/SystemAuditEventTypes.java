package com.ai.gateway.module.system.audit.service;

/**
 * 系统身份与授权审计事件类型，稳定值用于分页筛选和安全调查。
 */
public final class SystemAuditEventTypes {
    /** 登录成功。 */
    public static final String LOGIN_SUCCEEDED = "LOGIN_SUCCEEDED";
    /** 登录失败。 */
    public static final String LOGIN_FAILED = "LOGIN_FAILED";
    /** 主动退出。 */
    public static final String LOGOUT = "LOGOUT";
    /** 强制下线。 */
    public static final String FORCED_LOGOUT = "FORCED_LOGOUT";
    /** 用户自行修改密码。 */
    public static final String PASSWORD_CHANGED = "PASSWORD_CHANGED";
    /** 用户创建。 */
    public static final String USER_CREATED = "USER_CREATED";
    /** 用户资料更新。 */
    public static final String USER_UPDATED = "USER_UPDATED";
    /** 用户状态变化。 */
    public static final String USER_STATUS_CHANGED = "USER_STATUS_CHANGED";
    /** 密码重置。 */
    public static final String USER_PASSWORD_RESET = "USER_PASSWORD_RESET";
    /** 用户角色变化。 */
    public static final String USER_ROLES_CHANGED = "USER_ROLES_CHANGED";
    /** 角色创建。 */
    public static final String ROLE_CREATED = "ROLE_CREATED";
    /** 角色更新。 */
    public static final String ROLE_UPDATED = "ROLE_UPDATED";
    /** 角色状态变化。 */
    public static final String ROLE_STATUS_CHANGED = "ROLE_STATUS_CHANGED";
    /** 角色删除。 */
    public static final String ROLE_DELETED = "ROLE_DELETED";
    /** 角色权限变化。 */
    public static final String ROLE_PERMISSIONS_CHANGED = "ROLE_PERMISSIONS_CHANGED";
    /** 超级管理员变化。 */
    public static final String SUPER_ADMIN_CHANGED = "SUPER_ADMIN_CHANGED";
    /** 清空系统审计。 */
    public static final String AUDIT_CLEARED = "AUDIT_CLEARED";

    /** 常量容器不允许实例化。 */
    private SystemAuditEventTypes() {
    }
}
