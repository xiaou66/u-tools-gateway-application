package com.ai.gateway.module.ai.dashboard.controller.admin.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Gateway 运行概览响应，为 Dashboard 一次性提供口径一致的安全聚合数据。
 */
@Data
public class AdminAiDashboardOverviewRespVO {

    /** 配置资源有效数与总数。 */
    private List<ResourceSummary> resources;
    /** 系统用户规模。 */
    private UserSummary users;
    /** 最近 24 小时调用摘要。 */
    private CallSummary callSummary;
    /** 最近 7 个自然日调用趋势。 */
    private List<DailyTrend> dailyTrend;
    /** 最近调用安全摘要。 */
    private List<RecentAudit> recentCalls;
    /** 最近失败与结果未知调用摘要。 */
    private List<RecentAudit> recentFailures;
    /** MCP Server 同步状态。 */
    private List<McpServerSummary> mcpServers;
    /** 统计生成时间。 */
    private LocalDateTime generatedAt;

    /** 配置资源统计项。 */
    @Data
    public static class ResourceSummary {
        /** 稳定资源类型。 */
        private String type;
        /** 有效资源数。 */
        private Long available;
        /** 资源总数。 */
        private Long total;
    }

    /** 系统用户规模统计。 */
    @Data
    public static class UserSummary {
        /** 启用用户数。 */
        private Long enabled;
        /** 用户总数。 */
        private Long total;
    }

    /** 最近 24 小时调用统计。 */
    @Data
    public static class CallSummary {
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
        /** 成功率，无调用时为空。 */
        private BigDecimal successRate;
    }

    /** 单日调用趋势。 */
    @Data
    public static class DailyTrend {
        /** 自然日。 */
        private LocalDate date;
        /** 当日总调用量。 */
        private Long total;
        /** 当日失败与结果未知调用量。 */
        private Long failed;
    }

    /** Dashboard 最近调用项。 */
    @Data
    public static class RecentAudit {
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

    /** MCP Server 同步状态项。 */
    @Data
    public static class McpServerSummary {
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
