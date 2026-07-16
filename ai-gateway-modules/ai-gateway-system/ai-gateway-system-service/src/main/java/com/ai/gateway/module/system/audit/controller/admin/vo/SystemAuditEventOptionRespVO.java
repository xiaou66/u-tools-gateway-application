/*
 * 业务定位：向控制台暴露系统审计事件筛选选项。响应只包含稳定值和后端目录中的中文名称，
 * 防止前端维护重复映射。
 */
package com.ai.gateway.module.system.audit.controller.admin.vo;

import lombok.Data;

/** 系统审计事件下拉选项响应。 */
@Data
public class SystemAuditEventOptionRespVO {
    /** 稳定事件值。 */
    private String value;
    /** 中文事件名称。 */
    private String label;
}
