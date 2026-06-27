package com.ai.gateway.module.ai.skill.controller.admin.vo;

import com.ai.gateway.framework.common.pojo.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台 Skill 分页请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminAiSkillPageReqVO extends PageParam {
    /** 关键字，匹配 key 或 name。 */
    private String keyword;
    /** Skill 类型。 */
    private String type;
    /** 状态，1 启用，0 禁用。 */
    private Integer status;
}
