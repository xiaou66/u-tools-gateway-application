package com.ai.gateway.module.ai.skill.source.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 自建 Skill 草稿，保存未发布的目录编辑内容，避免编辑过程直接影响运行态。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_skill_draft")
public class AiSkillDraftDO extends BaseDO {
    /** 草稿主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 关联运行态 Skill。 */
    private Long installedSkillId;
    /** 草稿基于的快照。 */
    private Long baseSnapshotId;
    /** 草稿状态。 */
    private String draftStatus;
    /** 草稿来源，区分人工编辑和 AI 生成。 */
    private String origin;
    /** 发布前校验结果。 */
    private String validationResultJson;
    /** 创建人 ID。 */
    private Long createdBy;
    /** 最近修改人 ID。 */
    private Long updatedBy;
}
