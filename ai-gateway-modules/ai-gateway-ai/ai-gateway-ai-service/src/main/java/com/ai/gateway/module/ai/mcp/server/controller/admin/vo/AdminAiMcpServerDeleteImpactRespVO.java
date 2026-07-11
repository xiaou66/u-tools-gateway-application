package com.ai.gateway.module.ai.mcp.server.controller.admin.vo;

import lombok.Data;

/**
 * MCP Server 物理删除影响统计，供管理端在二次确认前展示不可逆清理范围。
 */
@Data
public class AdminAiMcpServerDeleteImpactRespVO {
    /** 将被删除的 Tool 快照数量。 */
    private int toolCount;
    /** 直接绑定 Server 的关系数量。 */
    private int serverRelationCount;
    /** 绑定具体 Tool 的关系数量。 */
    private int toolRelationCount;
    /** 两类关系涉及的去重 Capability 数量。 */
    private int affectedCapabilityCount;
}
