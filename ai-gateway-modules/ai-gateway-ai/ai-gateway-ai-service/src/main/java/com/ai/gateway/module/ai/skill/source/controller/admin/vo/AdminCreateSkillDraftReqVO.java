package com.ai.gateway.module.ai.skill.source.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 自建 Skill 草稿创建请求，草稿隔离未发布编辑，避免保存动作直接影响运行态。
 */
@Data
public class AdminCreateSkillDraftReqVO {
    /** 运行态 Skill ID，必须是 CUSTOM 编辑模式。 */
    @NotNull(message = "运行态 Skill ID 不能为空")
    private Long installedSkillId;
    /** 草稿来源，人工编辑可为空，AI 生成时传 AI_GENERATED 方便后续审计。 */
    private String origin;
}
