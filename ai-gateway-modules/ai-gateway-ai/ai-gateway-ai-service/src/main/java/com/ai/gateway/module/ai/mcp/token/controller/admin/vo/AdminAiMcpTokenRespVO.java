/*
 * 业务定位：向全局管理员展示 MCP Token 安全元数据，类型设计禁止承载明文或哈希。
 */
package com.ai.gateway.module.ai.mcp.token.controller.admin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 全局 MCP Token 安全元数据响应。 */
@Data
public class AdminAiMcpTokenRespVO {
    /** Token 主键。 */
    private Long id;
    /** 所属用户 ID。 */
    private Long userId;
    /** Token 展示名称。 */
    private String name;
    /** 绑定项目 ID。 */
    private Long projectId;
    /** 可选绑定场景 ID。 */
    private Long scenarioId;
    /** Token 状态。 */
    private Integer status;
    /** 过期时间。 */
    private LocalDateTime expiresAt;
    /** 最近使用时间。 */
    private LocalDateTime lastUsedTime;
    /** 最近使用 IP 摘要。 */
    private String lastUsedIp;
    /** 创建时间。 */
    private LocalDateTime createTime;
}
