package com.ai.gateway.module.ai.mcp.server.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 管理员创建外部 MCP Server 请求。
 */
@Data
public class AdminAiMcpServerCreateReqVO {
    /** Server 稳定标识，创建后不允许修改。 */
    @NotBlank
    private String key;

    /** Server 展示名称。 */
    @NotBlank
    private String name;

    /** MCP transport，第一版 stdio 仅预留。 */
    @NotBlank
    private String transport;

    /** 远程 MCP endpoint，stdio 预留配置可为空。 */
    private String endpoint;

    /** 非敏感连接配置 JSON。 */
    private String configJson;

    /** 服务级凭证 JSON，v0.1 原样保存且只允许固定 headers 结构。 */
    private String encryptedCredentialJson;

    /** Server 风险等级。 */
    @NotBlank
    private String riskLevel;
}
