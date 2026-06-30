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
     * 请求摘要，不保存完整请求体或响应体。
     */
    private String requestSummary;

    /**
     * 调用结果状态，取值为 success 或 failed。
     */
    private String resultStatus;

    /**
     * 失败原因摘要，截断后入库。
     */
    private String errorMessage;
}
