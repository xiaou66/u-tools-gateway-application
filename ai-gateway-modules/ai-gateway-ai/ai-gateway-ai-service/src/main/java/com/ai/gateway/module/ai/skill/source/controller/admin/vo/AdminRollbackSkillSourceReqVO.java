package com.ai.gateway.module.ai.skill.source.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Skill 回退请求，第一版只支持运行态 Skill 的单级整体回退。
 */
@Data
public class AdminRollbackSkillSourceReqVO {
    /** 运行态 Skill ID。 */
    @NotNull(message = "运行态 Skill ID 不能为空")
    private Long installedSkillId;
}
