package com.ai.gateway.module.ai.skill.source.controller.admin.vo;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * Skill Source 应用更新请求，按 SkillEntry 粒度选择要切换的候选快照。
 */
@Data
public class AdminApplySkillSourceUpdateReqVO {
    /** 来源 ID。 */
    @NotNull(message = "来源 ID 不能为空")
    private Long sourceId;
    /** 应用固定的目标 commit。 */
    @NotNull(message = "目标 commit 不能为空")
    private String targetCommitSha;
    /** 选择应用的条目 ID。 */
    @NotEmpty(message = "应用条目不能为空")
    private List<Long> entryIds;
}
