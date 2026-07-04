package com.ai.gateway.module.ai.skill.source.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Skill 条目实体，表示来源仓库内一个由适配器发现的稳定 Skill 目录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_skill_entry")
public class AiSkillEntryDO extends BaseDO {
    /** 条目主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 所属来源 ID。 */
    private Long sourceId;
    /** 来源内唯一标识，基于 relativePath 规范化生成。 */
    private String entryKey;
    /** Skill 目录相对仓库根目录路径。 */
    private String relativePath;
    /** 展示名称，来自 SKILL.md name 或目录名推断。 */
    private String name;
    /** Skill 描述。 */
    private String description;
    /** SKILL.md 声明版本，可为空。 */
    private String declaredVersion;
    /** 元数据质量，区分声明值、推断值和非法值。 */
    private String metadataQuality;
    /** 条目问题状态，用于列表直接展示 VALID、WARNING、INVALID 或 DUPLICATE。 */
    private String issueStatus;
    /** 条目问题摘要，详细诊断保存在 SourceScanReport。 */
    private String issueSummary;
    /** 最近一次扫描生成的快照 ID。 */
    private Long latestSnapshotId;
    /** 当前安装项 ID。 */
    private Long installedSkillId;
    /** 条目更新状态。 */
    private String updateStatus;
    /** 状态，1 启用，0 禁用。 */
    private Integer status;
}
