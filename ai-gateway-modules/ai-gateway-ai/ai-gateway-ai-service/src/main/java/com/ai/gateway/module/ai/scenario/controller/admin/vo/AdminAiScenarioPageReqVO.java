package com.ai.gateway.module.ai.scenario.controller.admin.vo;

import com.ai.gateway.framework.common.pojo.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台场景分页请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminAiScenarioPageReqVO extends PageParam {
    /** 关键字，匹配 key 或 name。 */
    private String keyword;
    /** 状态，1 启用，0 禁用。 */
    private Integer status;
}
