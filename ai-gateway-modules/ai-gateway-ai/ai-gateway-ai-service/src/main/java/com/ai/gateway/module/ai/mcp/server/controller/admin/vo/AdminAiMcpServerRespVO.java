package com.ai.gateway.module.ai.mcp.server.controller.admin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 外部 MCP Server 后台响应。
 */
@Data
public class AdminAiMcpServerRespVO {
    /** Server 主键。 */
    private Long id;
    /** Server 稳定标识。 */
    private String key;
    /** Server 展示名称。 */
    private String name;
    /** MCP transport。 */
    private String transport;
    /** 远程 MCP endpoint。 */
    private String endpoint;
    /** 非敏感连接配置 JSON。 */
    private String configJson;
    /** 是否已配置凭证；查询接口不回显凭证原文。 */
    private Boolean credentialConfigured;
    /** Server 风险等级。 */
    private String riskLevel;
    /** 启用状态。 */
    private Integer status;
    /** 最近一次同步时间。 */
    private LocalDateTime lastSyncTime;
    /** 最近一次同步状态。 */
    private String lastSyncStatus;
    /** 最近一次同步错误摘要。 */
    private String lastSyncError;
}
