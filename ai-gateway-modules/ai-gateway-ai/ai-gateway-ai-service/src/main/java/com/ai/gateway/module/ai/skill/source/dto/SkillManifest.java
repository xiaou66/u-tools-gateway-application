package com.ai.gateway.module.ai.skill.source.dto;

import lombok.Data;

/**
 * Skill 入口元数据，承载 SKILL.md frontmatter 的解析结果和推断来源。
 */
@Data
public class SkillManifest {
    /** Skill 名称，用于导入 entryKey 的候选值。 */
    private String name;
    /** Skill 描述。 */
    private String description;
    /** Skill 声明版本。 */
    private String version;
    /** 元数据质量，区分声明和推断。 */
    private String metadataQuality;
    /** Markdown 正文。 */
    private String body;
}
