package com.ai.gateway.module.ai.audit.service;

import lombok.Data;

/**
 * MCP 审计服务。
 *
 * <p>用于记录只读 MCP 工具调用摘要。当前不承担读取审计日志和策略决策职责，
 * 避免在只读上下文闭环阶段引入完整 Audit 后台范围。</p>
 */
public interface AiMcpAuditService {

    /**
     * 成功状态。
     */
    String STATUS_SUCCESS = "success";

    /**
     * 失败状态。
     */
    String STATUS_FAILED = "failed";

    /**
     * 记录 MCP 工具调用审计。
     *
     * @param command 审计记录命令
     */
    void record(RecordCommand command);

    /**
     * MCP 审计记录命令。
     *
     * <p>命令只携带摘要字段，不携带完整上下文正文。</p>
     */
    @Data
    class RecordCommand {
        /**
         * 调用用户 ID。
         */
        private Long userId;

        /**
         * 客户端类型。
         */
        private String clientType;

        /**
         * MCP 工具名称。
         */
        private String toolName;

        /**
         * 项目唯一标识。
         */
        private String projectKey;

        /**
         * 场景唯一标识。
         */
        private String scenarioKey;

        /**
         * 能力唯一标识。
         */
        private String capabilityKey;

        /**
         * 请求摘要。
         */
        private String requestSummary;

        /**
         * 结果状态。
         */
        private String resultStatus;

        /**
         * 错误信息摘要。
         */
        private String errorMessage;
    }
}
