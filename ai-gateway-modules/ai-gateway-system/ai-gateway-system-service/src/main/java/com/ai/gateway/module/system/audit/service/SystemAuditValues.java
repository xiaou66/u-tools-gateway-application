package com.ai.gateway.module.system.audit.service;

/**
 * 系统审计稳定分类值，避免各业务服务自行拼写目标类型与结果状态。
 */
public final class SystemAuditValues {
    /** 用户目标。 */
    public static final String TARGET_USER = "USER";
    /** 角色目标。 */
    public static final String TARGET_ROLE = "ROLE";
    /** 系统审计目标。 */
    public static final String TARGET_SYSTEM_AUDIT = "SYSTEM_AUDIT";
    /** 成功结果。 */
    public static final String RESULT_SUCCESS = "SUCCESS";
    /** 失败结果，与 MCP 审计状态词汇保持一致。 */
    public static final String RESULT_FAILED = "FAILED";

    /** 常量容器不允许实例化。 */
    private SystemAuditValues() {
    }
}
