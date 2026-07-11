package com.ai.gateway.module.ai.mcp.token.controller.app.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 创建用户 MCP Token 请求，Token 必须绑定项目以限制工具可见范围。
 */
@Data
public class AppCreateMcpAccessTokenReqVO {
    /** Token 展示名称，用于区分本地客户端或机器。 */
    @NotBlank
    private String name;

    /** Token 绑定项目 ID，运行时只能访问该项目上下文。 */
    @NotNull
    private Long projectId;

    /** Token 可选绑定场景 ID；为空时使用项目默认场景。 */
    private Long scenarioId;

    /** Token 可选过期时间；为空表示长期有效。 */
    private LocalDateTime expiresAt;
}
