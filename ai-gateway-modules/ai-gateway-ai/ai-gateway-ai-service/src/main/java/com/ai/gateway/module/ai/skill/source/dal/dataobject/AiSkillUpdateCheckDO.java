package com.ai.gateway.module.ai.skill.source.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * Skill 更新检查记录，用于审计每次远端扫描和 diff 摘要。
 */
@Data
@TableName("ai_skill_update_check")
public class AiSkillUpdateCheckDO {
    /** 检查记录主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 来源 ID。 */
    private Long sourceId;
    /** 检查前 commit。 */
    private String fromCommitSha;
    /** 检查到的远端 commit。 */
    private String toCommitSha;
    /** 检查状态。 */
    private String status;
    /** 更新摘要。 */
    private String summaryJson;
    /** 创建时间。 */
    private java.time.LocalDateTime createTime;
}
