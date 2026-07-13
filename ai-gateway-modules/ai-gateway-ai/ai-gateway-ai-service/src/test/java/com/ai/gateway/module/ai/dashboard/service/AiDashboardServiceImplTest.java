package com.ai.gateway.module.ai.dashboard.service;

import com.ai.gateway.module.ai.dashboard.controller.admin.vo.AdminAiDashboardOverviewRespVO;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryMapper;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.CallSummaryRow;
import com.ai.gateway.module.ai.dashboard.dal.mapper.AiDashboardQueryRows.UserSummaryRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Dashboard 聚合服务测试，固定时间窗口、成功率和趋势补零规则。
 */
@ExtendWith(MockitoExtension.class)
class AiDashboardServiceImplTest {

    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Shanghai");
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-07-12T04:00:00Z"), ZONE_ID);

    @Mock
    private AiDashboardQueryMapper dashboardQueryMapper;

    private AiDashboardServiceImpl dashboardService;

    /**
     * 每个用例使用固定时钟，避免自然日边界随执行机器变化。
     */
    @BeforeEach
    void setUp() {
        dashboardService = new AiDashboardServiceImpl(dashboardQueryMapper, FIXED_CLOCK);
        when(dashboardQueryMapper.selectResourceSummaries(any())).thenReturn(List.of());
        when(dashboardQueryMapper.selectDailyTrend(any(), any())).thenReturn(List.of());
        when(dashboardQueryMapper.selectRecentCalls(any(), any())).thenReturn(List.of());
        when(dashboardQueryMapper.selectRecentFailures(any(), any())).thenReturn(List.of());
        when(dashboardQueryMapper.selectMcpServerSummaries()).thenReturn(List.of());
    }

    /**
     * 没有流量时成功率必须为空，不能把无调用误报为全部成功。
     */
    @Test
    void getOverview_shouldReturnNullSuccessRateWhenNoCalls() {
        when(dashboardQueryMapper.selectCallSummary(any())).thenReturn(
                callSummary(new CallCounts(0, 0, 0, 0)));

        AdminAiDashboardOverviewRespVO result = dashboardService.getOverview();

        assertNull(result.getCallSummary().getSuccessRate());
        assertEquals(7, result.getDailyTrend().size());
        assertEquals(LocalDate.of(2026, 7, 6), result.getDailyTrend().getFirst().getDate());
        assertEquals(LocalDate.of(2026, 7, 12), result.getDailyTrend().getLast().getDate());
    }

    /**
     * UNKNOWN 属于总调用量，成功率分母不能只包含有明确结果的调用。
     */
    @Test
    void getOverview_shouldCalculateSuccessRateAcrossAllStatuses() {
        when(dashboardQueryMapper.selectCallSummary(any())).thenReturn(
                callSummary(new CallCounts(10, 7, 2, 1)));

        AdminAiDashboardOverviewRespVO result = dashboardService.getOverview();

        assertEquals(new BigDecimal("0.7000"), result.getCallSummary().getSuccessRate());
        assertEquals(1L, result.getCallSummary().getUnknown());
    }

    /** Dashboard 同时返回启用用户数与用户总数，不引入角色或安全趋势。 */
    @Test
    void getOverview_shouldIncludeUserSummary() {
        when(dashboardQueryMapper.selectCallSummary(any())).thenReturn(
                callSummary(new CallCounts(0, 0, 0, 0)));
        UserSummaryRow users = new UserSummaryRow();
        users.setEnabled(4L);
        users.setTotal(6L);
        when(dashboardQueryMapper.selectUserSummary()).thenReturn(users);

        AdminAiDashboardOverviewRespVO result = dashboardService.getOverview();

        assertEquals(4L, result.getUsers().getEnabled());
        assertEquals(6L, result.getUsers().getTotal());
    }

    /**
     * 构建数据库调用统计投影。
     */
    private CallSummaryRow callSummary(CallCounts counts) {
        CallSummaryRow row = new CallSummaryRow();
        row.setTotal(counts.total());
        row.setSuccess(counts.success());
        row.setFailed(counts.failed());
        row.setUnknown(counts.unknown());
        row.setBuiltin(4L);
        row.setExternalMcp(6L);
        return row;
    }

    /** 测试用三态调用统计。 */
    private record CallCounts(long total, long success, long failed, long unknown) {
    }
}
