package com.ai.gateway.module.ai.skill.source.dto;

import lombok.Data;

/**
 * 来源 manifest 探测结果，记录本次导入采用的协议类型和 manifest 文件位置。
 */
@Data
public class SkillSourceManifest {
    /** manifest 类型，例如 CLAUDE_PLUGIN、CODEX_PLUGIN 或 NONE。 */
    private String manifestType;
    /** manifest 相对仓库根目录路径，无 manifest 时为空。 */
    private String manifestPath;
    /** 适配器类型，用于选择路径发现策略。 */
    private String adapterType;
}
