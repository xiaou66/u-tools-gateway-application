package com.ai.gateway.module.ai.audit.controller.admin.vo;

import com.ai.gateway.framework.common.pojo.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * MCP 审计后台分页请求，提供运行排障所需的稳定组合筛选条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminAiMcpAuditPageReqVO extends PageParam {

    /** 查询窗口开始时间，包含边界。 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startTime;

    /** 查询窗口结束时间，包含边界。 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endTime;

    /** Project 稳定标识。 */
    private String projectKey;

    /** Scenario 稳定标识。 */
    private String scenarioKey;

    /** MCP Token 主键，历史 Token 删除后仍可按原 ID 查询。 */
    private Long tokenId;

    /** 工具来源，限定为内置上下文工具或外部 MCP 工具。 */
    private String toolSource;

    /** 外部 MCP Server 稳定标识。 */
    private String serverKey;

    /** Gateway 对外工具名称。 */
    private String toolName;

    /** 调用结果状态，限定为成功、失败或结果未知。 */
    private String resultStatus;
}
