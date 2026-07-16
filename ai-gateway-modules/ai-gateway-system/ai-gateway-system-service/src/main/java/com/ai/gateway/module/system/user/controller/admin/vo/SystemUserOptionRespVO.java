/*
 * 业务定位：受控下拉使用的最小用户响应。只暴露显示和提交选择所需字段，
 * 不泄露用户状态、角色、授权版本或登录信息。
 */
package com.ai.gateway.module.system.user.controller.admin.vo;

import lombok.Data;

/** 精简用户选项响应。 */
@Data
public class SystemUserOptionRespVO {
    /** 用户主键。 */
    private Long id;
    /** 稳定用户名。 */
    private String username;
    /** 用户展示名称。 */
    private String displayName;
}
