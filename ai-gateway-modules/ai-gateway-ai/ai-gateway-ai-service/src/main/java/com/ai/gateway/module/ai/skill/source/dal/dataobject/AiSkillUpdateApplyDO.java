package com.ai.gateway.module.ai.skill.source.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * Skill 更新应用记录，区分检查到新版本和实际切换运行态快照两个动作。
 */
@Data
@TableName("ai_skill_update_apply")
public class AiSkillUpdateApplyDO {
    /** 应用记录主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 来源 ID。 */
    private Long sourceId;
    /** 本次应用固定的目标 commit。 */
    private String targetCommitSha;
    /** 操作类型。 */
    private String operationType;
    /** 操作人 ID。 */
    private Long operatorId;
    /** 应用状态。 */
    private String applyStatus;
    /** 选中的条目列表。 */
    private String selectedEntriesJson;
    /** 每个条目的应用结果。 */
    private String resultJson;
    /** 单条目操作时的来源快照。 */
    private Long fromSnapshotId;
    /** 单条目操作时的目标快照。 */
    private Long toSnapshotId;
    /** 失败原因。 */
    private String errorMessage;
    /** 创建时间。 */
    private java.time.LocalDateTime createTime;
}
