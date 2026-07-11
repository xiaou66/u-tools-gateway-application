package com.ai.gateway.module.ai.mcp.token.controller.app.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * MCP Token 元数据响应，不包含明文 Token 或 Token 哈希。
 */
@Data
public class AppMcpAccessTokenRespVO {
    /** Token 主键。 */
    private Long id;

    /** Token 展示名称。 */
    private String name;

    /** Token 绑定项目 ID。 */
    private Long projectId;

    /** Token 可选绑定场景 ID。 */
    private Long scenarioId;

    /** Token 启用状态。 */
    private Integer status;

    /** Token 可选过期时间；为空表示长期有效。 */
    private LocalDateTime expiresAt;

    /** Token 创建时间。 */
    private LocalDateTime createTime;

    /** 最近一次使用时间。 */
    private LocalDateTime lastUsedTime;

    /** 最近一次使用 IP 摘要。 */
    private String lastUsedIp;
}
