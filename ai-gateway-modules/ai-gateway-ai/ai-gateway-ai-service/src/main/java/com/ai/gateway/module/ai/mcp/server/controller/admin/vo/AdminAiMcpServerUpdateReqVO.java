package com.ai.gateway.module.ai.mcp.server.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 管理员更新外部 MCP Server 请求，不允许修改 key 以保证工具暴露名稳定。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminAiMcpServerUpdateReqVO extends AdminAiMcpServerCreateReqVO {
    /** Server 主键。 */
    @NotNull
    private Long id;

    /** 显式清除已保存凭证；false 且凭证为空时保留原值。 */
    private Boolean clearCredential;
}
