package com.ai.gateway.module.ai.mcp.token.controller.app.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * MCP Token 创建响应，包含只展示一次的明文 Token。
 */
@Data
public class AppCreatedMcpAccessTokenRespVO {
    /** Token 主键，用于后续禁用或删除。 */
    private Long id;

    /** Token 展示名称。 */
    private String name;

    /** 明文 Token，只在创建成功时返回一次。 */
    private String plainToken;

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
}
