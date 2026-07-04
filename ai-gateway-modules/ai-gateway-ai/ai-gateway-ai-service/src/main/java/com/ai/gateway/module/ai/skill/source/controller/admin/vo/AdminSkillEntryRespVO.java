package com.ai.gateway.module.ai.skill.source.controller.admin.vo;

import lombok.Data;

/**
 * Skill Entry 响应对象，用于展示来源内单个 Skill 目录及其诊断状态。
 */
@Data
public class AdminSkillEntryRespVO {
    /** 条目 ID。 */
    private Long id;
    /** 来源 ID。 */
    private Long sourceId;
    /** 来源内唯一标识。 */
    private String entryKey;
    /** 名称。 */
    private String name;
    /** 描述。 */
    private String description;
    /** 相对路径。 */
    private String relativePath;
    /** 声明版本。 */
    private String declaredVersion;
    /** 元数据质量。 */
    private String metadataQuality;
    /** 问题状态。 */
    private String issueStatus;
    /** 问题摘要。 */
    private String issueSummary;
    /** 最近一次扫描生成的快照 ID。 */
    private Long latestSnapshotId;
    /** 当前安装项 ID。 */
    private Long installedSkillId;
    /** 更新状态。 */
    private String updateStatus;
}
