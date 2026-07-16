/*
 * 业务定位：系统审计操作者下拉的分页搜索请求。该入口不承载用户管理筛选语义，
 * 因此只允许用户名或显示名称关键词与通用分页参数。
 */
package com.ai.gateway.module.system.user.controller.admin.vo;

import com.ai.gateway.framework.common.pojo.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 精简用户选项分页请求。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SystemUserOptionPageReqVO extends PageParam {
    /** 同时匹配用户名或显示名称。 */
    private String keyword;
}
