package com.ai.gateway.module.ai.skill.source.controller.admin.vo;

import lombok.Data;

/**
 * 运行态 Skill 响应对象，用于后台展示可编辑、可回退和可下发的 Skill。
 */
@Data
public class AdminInstalledSkillRespVO {
    /** 安装项 ID。 */
    private Long id;
    /** 运行态全局唯一标识。 */
    private String skillKey;
    /** 展示名称。 */
    private String name;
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
    /** 上一个已应用版本。 */
    private Long previousSnapshotId;
    /** 本地编辑状态。 */
    private String localStatus;
    /** 远端更新状态。 */
    private String updateStatus;
    /** 启用状态。 */
    private Integer status;
}
