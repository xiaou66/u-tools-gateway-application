package com.ai.gateway.module.system.audit.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 系统审计事件目录契约测试，锁定事件完整性、业务顺序和未知事件失败语义。
 */
class SystemAuditEventCatalogTest {
    /** 目录必须完整覆盖固定事件，并以产品约定顺序返回中文名称。 */
    @Test
    void options_shouldExposeCompleteBusinessOrder() {
        List<SystemAuditEventCatalog.EventDefinition> options = SystemAuditEventCatalog.options();

        assertEquals(17, options.size());
        assertEquals(SystemAuditEventTypes.LOGIN_SUCCEEDED, options.get(0).value());
        assertEquals("登录成功", options.get(0).label());
        assertEquals(SystemAuditEventTypes.AUDIT_CLEARED, options.get(16).value());
        assertEquals(17, options.stream().map(SystemAuditEventCatalog.EventDefinition::value).distinct().count());
    }

    /** 未登记稳定值必须显式失败，防止页面展示不可追踪的事件。 */
    @Test
    void labelOf_shouldRejectUnregisteredEvent() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> SystemAuditEventCatalog.labelOf("UNKNOWN_EVENT"));

        assertEquals("系统审计包含未登记事件类型：UNKNOWN_EVENT", error.getMessage());
    }
}
