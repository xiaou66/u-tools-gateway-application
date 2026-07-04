package com.ai.gateway.module.ai.skill.source.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Skill 来源 diff，聚合来源级 commit 变化和条目级差异。
 */
@Data
public class SkillSourceDiff {
    /** 来源 ID。 */
    private Long sourceId;
    /** 当前 commit。 */
    private String currentCommitSha;
    /** 目标 commit。 */
    private String targetCommitSha;
    /** 来源是否存在更新。 */
    private boolean updateAvailable;
    /** 条目级 diff。 */
    private List<SkillEntryDiff> entries = new ArrayList<>();
}
