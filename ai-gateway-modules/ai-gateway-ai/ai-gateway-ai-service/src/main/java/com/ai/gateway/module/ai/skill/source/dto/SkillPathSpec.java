package com.ai.gateway.module.ai.skill.source.dto;

import lombok.Data;

/**
 * Adapter 输出的候选 Skill 路径声明，用于把不同来源协议归一到统一扫描模型。
 */
@Data
public class SkillPathSpec {
    /** Skill 目录相对仓库根目录的规范化路径。 */
    private String relativePath;
    /** 路径来源，便于扫描报告解释 manifest、递归扫描或兜底规则。 */
    private String source;
    /** 路径级诊断摘要，非空时通常表示该声明需要在报告里提示。 */
    private String issueSummary;
}
