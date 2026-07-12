package com.ai.gateway.module.ai.dashboard.service;

import com.ai.gateway.module.ai.dashboard.controller.admin.vo.AdminAiDashboardOverviewRespVO;

/**
 * Gateway 运行概览服务，以单一读取边界提供 Dashboard 所需聚合数据。
 */
public interface AiDashboardService {

    /**
     * 获取当前运行概览。
     *
     * @return 资源、调用、趋势与同步状态
     */
    AdminAiDashboardOverviewRespVO getOverview();
}
