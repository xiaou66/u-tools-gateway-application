package com.ai.gateway.module.ai.audit.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * MCP 只读工具调用审计日志实体。
 *
 * <p>该表只记录调用摘要和结果状态，不保存完整 Skill 正文或 MCP 响应体，
 * 避免审计数据膨胀并降低上下文内容重复持久化风险。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_mcp_audit_log")
public class AiMcpAuditLogDO extends BaseDO {

    /**
     * 审计日志主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 调用用户 ID，鉴权失败或无法解析时允许为空。
     */
    private Long userId;

    /**
     * 客户端类型，例如 codex 或 claude-code。
     */
    private String clientType;

    /**
     * MCP 工具名称，用于排查客户端读取了哪类上下文。
     */
    private String toolName;

    /**
     * 项目唯一标识摘要。
     */
    private String projectKey;

    /**
     * 场景唯一标识摘要。
     */
    private String scenarioKey;

    /**
     * 能力唯一标识摘要。
     */
    private String capabilityKey;

    /**
     * 工具来源，区分内置上下文工具和 Gateway 代理的外部 MCP 工具。
     */
    private String toolSource;

    /**
     * 用户 MCP Access Token ID。
     */
    private Long tokenId;

    /**
     * 外部 MCP Server 标识。
     */
    private String serverKey;

    /**
     * 外部 MCP 原始工具名。
     */
    private String externalToolName;

    /**
     * 工具调用耗时，单位毫秒。
     */
    private Long durationMs;

    /**
     * 请求摘要，不保存完整请求体或响应体。
     */
    private String requestSummary;

    /**
     * JSON 格式请求摘要，避免保存完整参数。
     */
    private String requestSummaryJson;

    /**
     * JSON 格式响应摘要，避免保存完整响应体。
     */
    private String responseSummaryJson;

    /**
     * 调用结果状态，取值为 success 或 failed。
     */
    private String resultStatus;

    /**
     * 失败原因摘要，截断后入库。
     */
    private String errorMessage;
}
