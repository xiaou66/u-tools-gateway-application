package com.ai.gateway.module.ai.audit.controller.admin.vo;

import com.ai.gateway.framework.common.pojo.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * MCP 审计筛选候选请求。
 *
 * <p>候选查询只允许在审计域内按固定字段读取历史摘要，避免前端为了填充筛选
 * 下拉而跨越多个资源管理权限边界。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminAiMcpAuditFilterOptionsReqVO extends PageParam {

    /** 候选字段：project、scenario、token、server 或 tool。 */
    private String field;

    /** 当前候选搜索关键词。 */
    private String keyword;

    /** 可选 Project 历史 key，用于收窄 Scenario 和工具候选。 */
    private String projectKey;

    /** 可选 Scenario 历史 key，用于收窄工具候选。 */
    private String scenarioKey;

    /** 可选工具来源，用于收窄工具候选。 */
    private String toolSource;

    /** 可选 MCP Server 历史 key，用于收窄工具候选。 */
    private String serverKey;
}
