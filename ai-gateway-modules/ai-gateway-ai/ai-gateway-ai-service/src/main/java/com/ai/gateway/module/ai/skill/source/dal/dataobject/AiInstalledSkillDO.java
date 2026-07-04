package com.ai.gateway.module.ai.skill.source.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 运行态 Skill 实体，统一承载同步和自建 Skill 在任务上下文中的启用版本。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_installed_skill")
public class AiInstalledSkillDO extends BaseDO {
    /** 安装项主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 运行态全局唯一标识。 */
    private String skillKey;
    /** 展示名称。 */
    private String name;
    /** Skill 类型。 */
    private String type;
    /** 主入口内容格式。 */
    private String contentFormat;
    /** 运行态来源类型。 */
    private String originType;
    /** 编辑模式。 */
    private String editMode;
    /** 来源 ID。 */
    private Long sourceId;
    /** 来源条目 ID。 */
    private Long entryId;
    /** 当前运行态快照 ID。 */
    private Long snapshotId;
    /** 上一个已应用版本，用于单级回退。 */
    private Long previousSnapshotId;
    /** 从同步 Skill fork 时的来源快照。 */
    private Long customBaseSnapshotId;
    /** 主入口文件路径。 */
    private String mainFilePath;
    /** 本地编辑状态。 */
    private String localStatus;
    /** 远端更新状态。 */
    private String updateStatus;
    /** 最近应用更新时间。 */
    private java.time.LocalDateTime lastAppliedAt;
    /** 最近回退时间。 */
    private java.time.LocalDateTime lastRollbackAt;
    /** 状态，1 启用，0 禁用。 */
    private Integer status;
}
