package com.ai.gateway.module.ai.skill.source.dto;

import lombok.Data;

/**
 * Skill 源文件摘要，用于目录 hash 和源树 hash 计算。
 */
@Data
public class SkillSourceFile {
    /** 文件相对路径。 */
    private String relativePath;
    /** 内容 hash。 */
    private String contentHash;
    /** 是否可执行。 */
    private boolean executable;
    /** 是否被忽略。 */
    private boolean ignored;
    /** 忽略原因。 */
    private String ignoreReason;
    /** hash 参与角色。 */
    private String hashRole;
}
