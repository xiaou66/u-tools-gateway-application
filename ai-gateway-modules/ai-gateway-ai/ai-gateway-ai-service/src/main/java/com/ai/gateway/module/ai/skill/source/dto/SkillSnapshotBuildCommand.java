package com.ai.gateway.module.ai.skill.source.dto;

import lombok.Data;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Skill 快照构建命令，固定一次扫描的工作树、来源 ID 与 Adapter 输出路径。
 */
@Data
public class SkillSnapshotBuildCommand {
    /** Git 检出根目录。 */
    private Path checkoutPath;
    /** 来源 ID。 */
    private Long sourceId;
    /** 固定 commit。 */
    private String commitSha;
    /** Adapter 发现出的候选 Skill 目录，必须相对仓库根目录。 */
    private List<SkillPathSpec> pathSpecs = new ArrayList<>();
}
