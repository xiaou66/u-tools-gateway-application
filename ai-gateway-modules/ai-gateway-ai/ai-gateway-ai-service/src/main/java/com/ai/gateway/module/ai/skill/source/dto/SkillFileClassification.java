package com.ai.gateway.module.ai.skill.source.dto;

import lombok.Data;

/**
 * Skill 文件分类结果，说明文件是否进入运行态、如何存储以及为何被忽略。
 */
@Data
public class SkillFileClassification {
    /** 内容类型。 */
    private String contentType;
    /** 存储方式。 */
    private String storageType;
    /** 是否被忽略。 */
    private boolean ignored;
    /** 忽略原因。 */
    private String ignoreReason;
    /** 是否下发本地 Runtime。 */
    private boolean runtimeIncluded;
    /** hash 参与角色。 */
    private String hashRole;
    /** 是否可执行。 */
    private boolean executable;
}
