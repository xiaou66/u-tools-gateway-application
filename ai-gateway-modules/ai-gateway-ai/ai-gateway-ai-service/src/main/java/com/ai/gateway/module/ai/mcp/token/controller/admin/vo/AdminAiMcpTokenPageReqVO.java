/*
 * 业务定位：承载全局 MCP Token 元数据分页条件，适用于凭据风险排查。
 */
package com.ai.gateway.module.ai.mcp.token.controller.admin.vo;

import com.ai.gateway.framework.common.pojo.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 全局 MCP Token 分页请求。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminAiMcpTokenPageReqVO extends PageParam {
    /** 可选用户 ID 筛选。 */
    private Long userId;
    /** 可选 Token 状态筛选。 */
    private Integer status;
}
