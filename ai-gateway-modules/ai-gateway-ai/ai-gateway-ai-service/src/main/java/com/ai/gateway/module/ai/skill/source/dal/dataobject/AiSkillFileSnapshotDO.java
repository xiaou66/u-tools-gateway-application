package com.ai.gateway.module.ai.skill.source.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * Skill 文件快照，保存目录快照中单个文件的内容引用和运行态下发策略。
 */
@Data
@TableName("ai_skill_file_snapshot")
public class AiSkillFileSnapshotDO {
    /** 文件快照主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 所属目录快照 ID。 */
    private Long snapshotId;
    /** 相对 Skill 目录的文件路径。 */
    private String relativePath;
    /** 原始字节内容 hash。 */
    private String contentHash;
    /** 文件大小。 */
    private Long sizeBytes;
    /** 内容类型。 */
    private String contentType;
    /** 存储方式。 */
    private String storageType;
    /** 小型文本文件内容。 */
    private String textContent;
    /** 大文件或二进制引用。 */
    private String blobRef;
    /** 是否可执行。 */
    private Boolean executable;
    /** 是否被忽略。 */
    private Boolean ignored;
    /** 忽略原因。 */
    private String ignoreReason;
    /** 是否下发给本地 Runtime。 */
    private Boolean runtimeIncluded;
    /** hash 参与角色。 */
    private String hashRole;
    /** 创建时间。 */
    private java.time.LocalDateTime createTime;
}
