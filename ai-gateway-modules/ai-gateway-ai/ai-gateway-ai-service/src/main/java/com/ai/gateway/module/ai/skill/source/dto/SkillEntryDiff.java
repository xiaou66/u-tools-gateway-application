package com.ai.gateway.module.ai.skill.source.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Skill 条目 diff，表示一个 SkillEntry 在目标 commit 下的运行态变化。
 */
@Data
public class SkillEntryDiff {
    /** 条目 ID。 */
    private Long entryId;
    /** 条目 key。 */
    private String entryKey;
    /** Entry diff 状态。 */
    private String status;
    /** 文件级 diff。 */
    private List<SkillFileDiff> files = new ArrayList<>();
}
