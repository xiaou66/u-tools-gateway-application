package com.ai.gateway.module.ai.skill.source.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 自建 Skill 草稿文件，记录新增、修改或删除操作，发布时合成为新的目录快照。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_skill_draft_file")
public class AiSkillDraftFileDO extends BaseDO {
    /** 草稿文件主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 所属草稿 ID。 */
    private Long draftId;
    /** 文件相对路径。 */
    private String relativePath;
    /** 文件操作类型。 */
    private String operation;
    /** 内容类型。 */
    private String contentType;
    /** 文本内容。 */
    private String textContent;
    /** 大文件或二进制引用。 */
    private String blobRef;
    /** 内容 hash。 */
    private String contentHash;
}
