package com.ai.gateway.module.ai.skill.source.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * Skill 目录快照，保存某个来源 commit 或自建发布版本下的完整运行态目录。
 */
@Data
@TableName("ai_skill_snapshot")
public class AiSkillSnapshotDO {
    /** 快照主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 来源 ID，自建 Skill 可以为空。 */
    private Long sourceId;
    /** 条目 ID，自建 Skill 可以为空。 */
    private Long entryId;
    /** 快照对应的远端 commit 或本地发布标识。 */
    private String commitSha;
    /** 运行态目录 hash，只计算 runtimeIncluded 文件。 */
    private String directoryHash;
    /** 源目录整体 hash，包含 ignored/reportOnly 文件元数据。 */
    private String sourceTreeHash;
    /** SKILL.md 文件 hash。 */
    private String mainFileHash;
    /** 快照来源，区分远端、自建和 fork。 */
    private String snapshotOrigin;
    /** 自建或 fork 快照的基准快照。 */
    private Long baseSnapshotId;
    /** 快照说明。 */
    private String snapshotNote;
    /** 创建人 ID。 */
    private Long createdBy;
    /** 快照解析出的 Skill 名称。 */
    private String skillName;
    /** 快照解析出的 Skill 描述。 */
    private String skillDescription;
    /** Skill 声明版本。 */
    private String declaredVersion;
    /** 文件数量。 */
    private Integer fileCount;
    /** 快照校验状态。 */
    private String snapshotStatus;
    /** 解析失败原因。 */
    private String parseError;
    /** 创建时间。 */
    private java.time.LocalDateTime createTime;
}
