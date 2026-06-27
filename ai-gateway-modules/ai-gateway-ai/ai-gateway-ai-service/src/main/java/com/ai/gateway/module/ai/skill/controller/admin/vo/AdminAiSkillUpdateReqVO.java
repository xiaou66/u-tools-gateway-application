package com.ai.gateway.module.ai.skill.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台 Skill 更新请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminAiSkillUpdateReqVO extends AdminAiSkillCreateReqVO {
    /** Skill ID。 */
    @NotNull(message = "Skill ID 不能为空")
    private Long id;
}
