package com.ai.gateway.module.ai.skill.source.dto;

import lombok.Data;

import java.nio.file.Path;

/**
 * Git 来源检出结果，只描述远端仓库固定 commit 后的工作树。
 */
@Data
public class GitSkillSourceCheckout {
    /** 临时检出目录。 */
    private Path checkoutPath;
    /** 固定的 commit SHA。 */
    private String commitSha;
}
