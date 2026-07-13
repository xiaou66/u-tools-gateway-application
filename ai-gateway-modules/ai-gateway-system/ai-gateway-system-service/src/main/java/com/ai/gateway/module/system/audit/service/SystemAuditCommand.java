package com.ai.gateway.module.system.audit.service;

import lombok.Data;

import java.util.Map;

/**
 * 系统审计写入命令，摘要使用结构化字段以便统一执行敏感信息白名单。
 */
@Data
public class SystemAuditCommand {
    /** 稳定事件类型。 */
    private String eventType;
    /** 操作者用户 ID。 */
    private Long operatorUserId;
    /** 操作者展示快照。 */
    private String operatorDisplaySnapshot;
    /** 目标类型。 */
    private String targetType;
    /** 目标 ID。 */
    private Long targetId;
    /** 目标展示快照。 */
    private String targetDisplaySnapshot;
    /** 来源 IP。 */
    private String sourceIp;
    /** SUCCESS 或 FAILURE。 */
    private String resultStatus;
    /** 只允许安全白名单字段的变更摘要。 */
    private Map<String, Object> summary;
    /** 内部失败分类，不包含输入值与堆栈。 */
    private String errorSummary;
}
