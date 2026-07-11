package com.ai.gateway.module.ai.mcp.server.controller.admin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 外部 MCP Tool 快照后台响应。
 */
@Data
public class AdminAiMcpToolRespVO {
    /** 工具快照主键。 */
    private Long id;
    /** 所属 Server ID。 */
    private Long serverId;
    /** 外部 MCP 原始工具名。 */
    private String name;
    /** Gateway 对外暴露工具名。 */
    private String exposedName;
    /** 工具展示名称。 */
    private String displayName;
    /** 工具说明。 */
    private String description;
    /** 输入 schema JSON。 */
    private String inputSchemaJson;
    /** 风险等级。 */
    private String riskLevel;
    /** 启用状态。 */
    private Integer status;
    /** 同步状态。 */
    private String syncState;
    /** 最近一次同步时间。 */
    private LocalDateTime lastSyncTime;
}
