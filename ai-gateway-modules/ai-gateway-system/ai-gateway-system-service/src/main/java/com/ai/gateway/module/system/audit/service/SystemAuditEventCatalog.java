/*
 * 业务定位：系统审计事件的唯一目录。适用于后端写入校验、接口中文名称和前端筛选选项；
 * 事件稳定值、中文名称和业务顺序集中维护，避免多处映射发生漂移。
 */
package com.ai.gateway.module.system.audit.service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 系统审计事件稳定值与中文名称目录。 */
public final class SystemAuditEventCatalog {
    /** 固定业务顺序的全部事件定义。 */
    private static final List<EventDefinition> OPTIONS = List.of(
            event(SystemAuditEventTypes.LOGIN_SUCCEEDED, "登录成功"),
            event(SystemAuditEventTypes.LOGIN_FAILED, "登录失败"),
            event(SystemAuditEventTypes.LOGOUT, "主动退出"),
            event(SystemAuditEventTypes.FORCED_LOGOUT, "强制下线"),
            event(SystemAuditEventTypes.PASSWORD_CHANGED, "修改密码"),
            event(SystemAuditEventTypes.USER_CREATED, "创建用户"),
            event(SystemAuditEventTypes.USER_UPDATED, "更新用户资料"),
            event(SystemAuditEventTypes.USER_STATUS_CHANGED, "用户状态变化"),
            event(SystemAuditEventTypes.USER_PASSWORD_RESET, "重置用户密码"),
            event(SystemAuditEventTypes.USER_ROLES_CHANGED, "用户角色变化"),
            event(SystemAuditEventTypes.ROLE_CREATED, "创建角色"),
            event(SystemAuditEventTypes.ROLE_UPDATED, "更新角色"),
            event(SystemAuditEventTypes.ROLE_STATUS_CHANGED, "角色状态变化"),
            event(SystemAuditEventTypes.ROLE_DELETED, "删除角色"),
            event(SystemAuditEventTypes.ROLE_PERMISSIONS_CHANGED, "角色权限变化"),
            event(SystemAuditEventTypes.SUPER_ADMIN_CHANGED, "超级管理员变化"),
            event(SystemAuditEventTypes.AUDIT_CLEARED, "清空系统审计"));
    /** 按稳定值读取定义，未知事件必须失败。 */
    private static final Map<String, EventDefinition> BY_VALUE = OPTIONS.stream()
            .collect(Collectors.toUnmodifiableMap(EventDefinition::value, Function.identity()));

    /** 返回不可变事件选项目录。 */
    public static List<EventDefinition> options() {
        return OPTIONS;
    }

    /** 读取固定中文名称，未知事件表示生产者未登记契约。 */
    public static String labelOf(String value) {
        EventDefinition definition = BY_VALUE.get(value);
        if (definition == null) {
            throw new IllegalStateException("系统审计包含未登记事件类型：" + value);
        }
        return definition.label();
    }

    /** 创建单条事件定义。 */
    private static EventDefinition event(String value, String label) {
        return new EventDefinition(value, label);
    }

    /** 事件稳定值与中文名称。 */
    public record EventDefinition(String value, String label) {
    }

    /** 常量目录不允许实例化。 */
    private SystemAuditEventCatalog() {
    }
}
