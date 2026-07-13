package com.ai.gateway.module.ai.dashboard.dal.mapper;

import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.CallSummaryRow;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.DailyTrendRow;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.McpServerSummaryRow;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.RecentAuditRow;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.ResourceSummaryRow;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.UserSummaryRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Dashboard 聚合查询 Mapper，在数据库侧完成计数、时间分桶和结果裁剪。
 */
@Mapper
public interface AiDashboardQueryMapper {

    /** 查询各资源有效数与总数。 */
    List<ResourceSummaryRow> selectResourceSummaries(@Param("now") LocalDateTime now);

    /** 查询启用用户数与用户总数。 */
    UserSummaryRow selectUserSummary();

    /** 查询滚动时间窗口内的调用统计。 */
    CallSummaryRow selectCallSummary(@Param("since") LocalDateTime since);

    /** 查询自然日趋势，缺失日期由服务层补零。 */
    List<DailyTrendRow> selectDailyTrend(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    /** 查询最近调用安全摘要。 */
    List<RecentAuditRow> selectRecentCalls(@Param("since") LocalDateTime since, @Param("limit") Integer limit);

    /** 查询最近失败与结果未知调用安全摘要。 */
    List<RecentAuditRow> selectRecentFailures(@Param("since") LocalDateTime since, @Param("limit") Integer limit);

    /** 查询 MCP Server 最近同步状态。 */
    List<McpServerSummaryRow> selectMcpServerSummaries();
}
