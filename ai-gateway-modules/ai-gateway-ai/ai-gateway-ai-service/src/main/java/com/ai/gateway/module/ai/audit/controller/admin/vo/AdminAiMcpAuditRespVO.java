package com.ai.gateway.module.ai.audit.controller.admin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * MCP 审计后台响应，只暴露排障摘要，不包含 Token 哈希、凭证或完整调用正文。
 */
@Data
public class AdminAiMcpAuditRespVO {

    /** 审计主键。 */
    private Long id;
    /** 调用用户 ID。 */
    private Long userId;
    /** 客户端类型。 */
    private String clientType;
    /** Gateway 对外工具名称。 */
    private String toolName;
    /** Project 稳定标识。 */
    private String projectKey;
    /** Scenario 稳定标识。 */
    private String scenarioKey;
    /** Capability 稳定标识。 */
    private String capabilityKey;
    /** 工具来源。 */
    private String toolSource;
    /** MCP Token 主键。 */
    private Long tokenId;
    /** Token 安全展示名称，删除后使用原 ID 占位。 */
    private String tokenDisplayName;
    /** 外部 MCP Server 稳定标识。 */
    private String serverKey;
    /** 外部 MCP 原始工具名。 */
    private String externalToolName;
    /** 调用耗时，单位毫秒。 */
    private Long durationMs;
    /** 人类可读请求摘要。 */
    private String requestSummary;
    /** JSON 请求元数据摘要。 */
    private String requestSummaryJson;
    /** JSON 响应元数据摘要。 */
    private String responseSummaryJson;
    /** 调用结果状态。 */
    private String resultStatus;
    /** 失败或结果未知时的错误摘要。 */
    private String errorMessage;
    /** 调用发生时间。 */
    private LocalDateTime createTime;
}
