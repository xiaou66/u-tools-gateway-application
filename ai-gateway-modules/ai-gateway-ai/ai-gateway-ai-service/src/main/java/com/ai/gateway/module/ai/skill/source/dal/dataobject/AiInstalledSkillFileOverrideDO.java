package com.ai.gateway.module.ai.skill.source.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 同步 Skill 文件覆盖实体，表达本地对远端快照既有文本文件的修改。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_installed_skill_file_override")
public class AiInstalledSkillFileOverrideDO extends BaseDO {
    /** 覆盖主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 运行态 Skill ID。 */
    private Long installedSkillId;
    /** 被覆盖文件路径。 */
    private String relativePath;
    /** 编辑基于的快照 ID。 */
    private Long baseSnapshotId;
    /** 编辑前文件 hash。 */
    private String baseContentHash;
    /** 编辑后文件 hash。 */
    private String overrideContentHash;
    /** 内容类型。 */
    private String contentType;
    /** 文本覆盖内容。 */
    private String textContent;
    /** 大文件覆盖引用。 */
    private String blobRef;
}
