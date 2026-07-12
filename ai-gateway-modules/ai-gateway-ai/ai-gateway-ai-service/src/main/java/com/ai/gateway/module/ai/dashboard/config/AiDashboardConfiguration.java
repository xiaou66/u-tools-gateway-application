package com.ai.gateway.module.ai.dashboard.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Dashboard 时间依赖配置，使生产环境使用部署时区，测试可以注入固定时钟。
 */
@Configuration
public class AiDashboardConfiguration {

    /**
     * 提供系统默认时区时钟，保持统计窗口与部署环境时区一致。
     */
    @Bean
    public Clock dashboardClock() {
        return Clock.systemDefaultZone();
    }
}
