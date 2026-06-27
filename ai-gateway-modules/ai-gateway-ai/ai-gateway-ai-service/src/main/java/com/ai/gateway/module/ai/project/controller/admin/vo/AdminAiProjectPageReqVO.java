package com.ai.gateway.module.ai.project.controller.admin.vo;

import com.ai.gateway.framework.common.pojo.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台项目分页请求，支持关键字和状态筛选。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminAiProjectPageReqVO extends PageParam {
    /**
     * 关键字，匹配 key、name 或 displayName。
     */
    private String keyword;

    /**
     * 状态，1 启用，0 禁用。
     */
    private Integer status;
}
