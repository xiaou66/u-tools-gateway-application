package com.ai.gateway.module.system.audit.controller.admin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 系统审计详情响应，不包含任何凭据或摘要哈希。 */
@Data
public class SystemAuditRespVO {
    /** 审计 ID。 */
    private Long id;
    /** 事件类型。 */
    private String eventType;
    /** 事件中文名称。 */
    private String eventName;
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
    /** 结果状态。 */
    private String resultStatus;
    /** 安全变更摘要 JSON。 */
    private String changeSummary;
    /** 内部失败分类。 */
    private String errorSummary;
    /** 事件发生时间。 */
    private LocalDateTime occurredAt;
}
