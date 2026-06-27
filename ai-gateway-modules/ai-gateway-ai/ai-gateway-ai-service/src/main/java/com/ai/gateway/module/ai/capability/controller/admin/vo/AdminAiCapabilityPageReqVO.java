package com.ai.gateway.module.ai.capability.controller.admin.vo;

import com.ai.gateway.framework.common.pojo.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台能力分页请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminAiCapabilityPageReqVO extends PageParam {
    /** 关键字，匹配 key 或 name。 */
    private String keyword;
    /** 能力类型。 */
    private String type;
    /** 风险等级。 */
    private String riskLevel;
    /** 状态，1 启用，0 禁用。 */
    private Integer status;
}
