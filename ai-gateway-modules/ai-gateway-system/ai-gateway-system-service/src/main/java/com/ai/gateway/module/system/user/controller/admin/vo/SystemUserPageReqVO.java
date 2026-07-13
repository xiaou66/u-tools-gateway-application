package com.ai.gateway.module.system.user.controller.admin.vo;

import com.ai.gateway.framework.common.pojo.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 用户分页筛选请求。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SystemUserPageReqVO extends PageParam {
    /** 匹配用户名或展示名称的关键字。 */
    private String keyword;
    /** 启用状态筛选。 */
    private Boolean enabled;
}
