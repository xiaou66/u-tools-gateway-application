package com.ai.gateway.module.system.role.controller.admin.vo;

import com.ai.gateway.framework.common.pojo.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 角色分页筛选请求。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SystemRolePageReqVO extends PageParam {
    /** 编码或名称关键字。 */
    private String keyword;
    /** 启用状态筛选。 */
    private Boolean enabled;
}
