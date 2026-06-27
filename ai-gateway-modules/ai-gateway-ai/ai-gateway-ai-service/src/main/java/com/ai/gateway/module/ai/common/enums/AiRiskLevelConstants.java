package com.ai.gateway.module.ai.common.enums;

import java.util.Set;

/**
 * AI 能力风险等级常量，用于第一批内置风险过滤。
 *
 * <p>完整 Policy 模型后续再实现；当前先用固定集合保证高风险能力不会进入可用上下文。</p>
 */
public interface AiRiskLevelConstants {
    /**
     * 低风险能力。
     */
    String LOW = "low";

    /**
     * 中风险能力。
     */
    String MEDIUM = "medium";

    /**
     * 高风险能力。
     */
    String HIGH = "high";

    /**
     * 极高风险能力。
     */
    String CRITICAL = "critical";

    /**
     * 第一批默认允许返回的风险等级。
     */
    Set<String> ALLOWED_LEVELS = Set.of(LOW, MEDIUM);

    /**
     * 第一批默认阻断的风险等级。
     */
    Set<String> BLOCKED_LEVELS = Set.of(HIGH, CRITICAL);
}
