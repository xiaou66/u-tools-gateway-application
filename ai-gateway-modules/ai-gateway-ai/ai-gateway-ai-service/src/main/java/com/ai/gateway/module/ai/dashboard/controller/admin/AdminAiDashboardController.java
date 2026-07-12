package com.ai.gateway.module.ai.dashboard.controller.admin;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.module.ai.dashboard.controller.admin.vo.AdminAiDashboardOverviewRespVO;
import com.ai.gateway.module.ai.dashboard.service.AiDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Gateway 运行概览后台接口，为登录后的管理首页提供单次聚合读取。
 */
@RestController
@RequestMapping("/ai/dashboard")
@RequiredArgsConstructor
public class AdminAiDashboardController {

    private final AiDashboardService dashboardService;

    /**
     * 获取当前 Gateway 运行概览。
     */
    @GetMapping("/overview")
    public CommonResult<AdminAiDashboardOverviewRespVO> overview() {
        return CommonResult.success(dashboardService.getOverview());
    }
}
