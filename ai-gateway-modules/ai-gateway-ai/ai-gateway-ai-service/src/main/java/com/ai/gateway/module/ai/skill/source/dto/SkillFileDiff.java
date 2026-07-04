package com.ai.gateway.module.ai.skill.source.dto;

import lombok.Data;

/**
 * Skill 文件 diff，供更新抽屉展示文件级变化，不作为应用粒度。
 */
@Data
public class SkillFileDiff {
    /** 文件路径。 */
    private String relativePath;
    /** 文件变化类型。 */
    private String changeType;
    /** 旧文件 hash。 */
    private String oldHash;
    /** 新文件 hash。 */
    private String newHash;
}
