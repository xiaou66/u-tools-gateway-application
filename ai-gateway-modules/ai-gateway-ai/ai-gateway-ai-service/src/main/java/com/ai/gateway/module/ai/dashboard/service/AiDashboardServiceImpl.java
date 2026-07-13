package com.ai.gateway.module.ai.dashboard.service;

import com.ai.gateway.module.ai.dashboard.controller.admin.vo.AdminAiDashboardOverviewRespVO;
import com.ai.gateway.module.ai.dashboard.controller.admin.vo.AdminAiDashboardOverviewRespVO.CallSummary;
import com.ai.gateway.module.ai.dashboard.controller.admin.vo.AdminAiDashboardOverviewRespVO.DailyTrend;
import com.ai.gateway.module.ai.dashboard.controller.admin.vo.AdminAiDashboardOverviewRespVO.McpServerSummary;
import com.ai.gateway.module.ai.dashboard.controller.admin.vo.AdminAiDashboardOverviewRespVO.RecentAudit;
import com.ai.gateway.module.ai.dashboard.controller.admin.vo.AdminAiDashboardOverviewRespVO.ResourceSummary;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryMapper;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.CallSummaryRow;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.DailyTrendRow;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.McpServerSummaryRow;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.RecentAuditRow;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.ResourceSummaryRow;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.UserSummaryRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Dashboard 聚合服务实现，负责时间窗口、成功率与缺失自然日补零。
 */
@Service
@RequiredArgsConstructor
public class AiDashboardServiceImpl implements AiDashboardService {

    private static final int TREND_DAYS = 7;
    private static final int RECENT_LIMIT = 10;
    private static final int RATE_SCALE = 4;

    private final AiDashboardQueryMapper dashboardQueryMapper;
    private final Clock clock;

    /**
     * 按同一生成时间装配全部聚合数据，避免跨越自然日时各区块口径漂移。
     */
    @Override
    public AdminAiDashboardOverviewRespVO getOverview() {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime since = now.minusHours(24);
        LocalDate firstDate = now.toLocalDate().minusDays(TREND_DAYS - 1L);
        LocalDateTime trendStart = firstDate.atStartOfDay();
        LocalDateTime trendEnd = now.toLocalDate().plusDays(1).atStartOfDay();

        AdminAiDashboardOverviewRespVO result = new AdminAiDashboardOverviewRespVO();
        result.setResources(dashboardQueryMapper.selectResourceSummaries(now).stream().map(this::toResource).toList());
        result.setUsers(toUserSummary(dashboardQueryMapper.selectUserSummary()));
        result.setCallSummary(toCallSummary(dashboardQueryMapper.selectCallSummary(since)));
        result.setDailyTrend(fillDailyTrend(firstDate, dashboardQueryMapper.selectDailyTrend(trendStart, trendEnd)));
        result.setRecentCalls(dashboardQueryMapper.selectRecentCalls(since, RECENT_LIMIT).stream().map(this::toRecent).toList());
        result.setRecentFailures(dashboardQueryMapper.selectRecentFailures(since, RECENT_LIMIT).stream().map(this::toRecent).toList());
        result.setMcpServers(dashboardQueryMapper.selectMcpServerSummaries().stream().map(this::toMcpServer).toList());
        result.setGeneratedAt(now);
        return result;
    }

    /** 转换调用摘要并按全部三态计算成功率。 */
    private CallSummary toCallSummary(CallSummaryRow row) {
        CallSummary result = new CallSummary();
        long total = value(row == null ? null : row.getTotal());
        result.setTotal(total);
        result.setSuccess(value(row == null ? null : row.getSuccess()));
        result.setFailed(value(row == null ? null : row.getFailed()));
        result.setUnknown(value(row == null ? null : row.getUnknown()));
        result.setBuiltin(value(row == null ? null : row.getBuiltin()));
        result.setExternalMcp(value(row == null ? null : row.getExternalMcp()));
        if (total > 0) {
            result.setSuccessRate(BigDecimal.valueOf(result.getSuccess())
                    .divide(BigDecimal.valueOf(total), RATE_SCALE, RoundingMode.HALF_UP));
        }
        return result;
    }

    /** 将数据库稀疏趋势补齐为连续七个自然日。 */
    private List<DailyTrend> fillDailyTrend(LocalDate firstDate, List<DailyTrendRow> rows) {
        Map<LocalDate, DailyTrendRow> byDate = rows.stream()
                .collect(Collectors.toMap(DailyTrendRow::getDate, Function.identity()));
        return IntStream.range(0, TREND_DAYS)
                .mapToObj(offset -> dailyTrend(firstDate.plusDays(offset), byDate.get(firstDate.plusDays(offset))))
                .toList();
    }

    /** 转换单日趋势，缺失行按零处理。 */
    private DailyTrend dailyTrend(LocalDate date, DailyTrendRow row) {
        DailyTrend result = new DailyTrend();
        result.setDate(date);
        result.setTotal(value(row == null ? null : row.getTotal()));
        result.setFailed(value(row == null ? null : row.getFailed()));
        return result;
    }

    /** 转换资源有效数与总数。 */
    private ResourceSummary toResource(ResourceSummaryRow row) {
        ResourceSummary result = new ResourceSummary();
        result.setType(row.getType());
        result.setAvailable(value(row.getAvailable()));
        result.setTotal(value(row.getTotal()));
        return result;
    }

    /** 转换用户规模，空聚合结果按零处理。 */
    private AdminAiDashboardOverviewRespVO.UserSummary toUserSummary(UserSummaryRow row) {
        AdminAiDashboardOverviewRespVO.UserSummary result = new AdminAiDashboardOverviewRespVO.UserSummary();
        result.setEnabled(value(row == null ? null : row.getEnabled()));
        result.setTotal(value(row == null ? null : row.getTotal()));
        return result;
    }

    /** 转换最近审计的安全摘要字段。 */
    private RecentAudit toRecent(RecentAuditRow row) {
        RecentAudit result = new RecentAudit();
        result.setId(row.getId());
        result.setCreateTime(row.getCreateTime());
        result.setProjectKey(row.getProjectKey());
        result.setScenarioKey(row.getScenarioKey());
        result.setToolName(row.getToolName());
        result.setToolSource(row.getToolSource());
        result.setDurationMs(row.getDurationMs());
        result.setResultStatus(row.getResultStatus());
        result.setErrorMessage(row.getErrorMessage());
        return result;
    }

    /** 转换 MCP Server 现有同步状态，不执行主动探活。 */
    private McpServerSummary toMcpServer(McpServerSummaryRow row) {
        McpServerSummary result = new McpServerSummary();
        result.setId(row.getId());
        result.setKey(row.getKey());
        result.setName(row.getName());
        result.setStatus(row.getStatus());
        result.setLastSyncTime(row.getLastSyncTime());
        result.setLastSyncStatus(row.getLastSyncStatus());
        result.setLastSyncError(row.getLastSyncError());
        return result;
    }

    /** 将数据库聚合空值统一为零。 */
    private long value(Long value) {
        return value == null ? 0L : value;
    }
}
