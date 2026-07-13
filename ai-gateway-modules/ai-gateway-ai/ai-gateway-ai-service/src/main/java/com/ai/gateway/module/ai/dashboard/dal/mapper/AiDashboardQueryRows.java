package com.ai.gateway.module.ai.dashboard.dal.mapper;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Dashboard 数据库查询投影集合，只承载聚合 SQL 与服务层之间的只读数据。
 */
public final class AiDashboardQueryRows {

    private AiDashboardQueryRows() {
    }

    /** 资源有效数与总数投影。 */
    @Data
    public static class ResourceSummaryRow {
        /** 稳定资源类型。 */
        private String type;
        /** 有效资源数。 */
        private Long available;
        /** 资源总数。 */
        private Long total;
    }

    /** 系统用户规模投影。 */
    @Data
    public static class UserSummaryRow {
        /** 启用用户数。 */
        private Long enabled;
        /** 用户总数。 */
        private Long total;
    }

    /** 最近 24 小时调用统计投影。 */
    @Data
    public static class CallSummaryRow {
        /** 总调用量。 */
        private Long total;
        /** 成功调用量。 */
        private Long success;
        /** 失败调用量。 */
        private Long failed;
        /** 结果未知调用量。 */
        private Long unknown;
        /** 内置工具调用量。 */
        private Long builtin;
        /** 外部 MCP 工具调用量。 */
        private Long externalMcp;
    }

    /** 单日调用趋势投影。 */
    @Data
    public static class DailyTrendRow {
        /** 部署时区自然日。 */
        private LocalDate date;
        /** 当日总调用量。 */
        private Long total;
        /** 当日失败与未知调用量。 */
        private Long failed;
    }

    /** Dashboard 最近审计摘要投影。 */
    @Data
    public static class RecentAuditRow {
        /** 审计主键。 */
        private Long id;
        /** 调用时间。 */
        private LocalDateTime createTime;
        /** Project 标识。 */
        private String projectKey;
        /** Scenario 标识。 */
        private String scenarioKey;
        /** Gateway 工具名。 */
        private String toolName;
        /** 工具来源。 */
        private String toolSource;
        /** 调用耗时。 */
        private Long durationMs;
        /** 结果状态。 */
        private String resultStatus;
        /** 错误摘要。 */
        private String errorMessage;
    }

    /** MCP Server 同步状态投影。 */
    @Data
    public static class McpServerSummaryRow {
        /** Server 主键。 */
        private Long id;
        /** Server 稳定标识。 */
        private String key;
        /** Server 展示名称。 */
        private String name;
        /** 启用状态。 */
        private Integer status;
        /** 最近同步时间。 */
        private LocalDateTime lastSyncTime;
        /** 最近同步状态。 */
        private String lastSyncStatus;
        /** 最近同步错误摘要。 */
        private String lastSyncError;
    }
}
