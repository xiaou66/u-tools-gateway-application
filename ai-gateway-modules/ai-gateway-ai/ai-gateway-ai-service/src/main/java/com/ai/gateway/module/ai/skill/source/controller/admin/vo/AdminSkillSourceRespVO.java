package com.ai.gateway.module.ai.skill.source.controller.admin.vo;

import lombok.Data;

/**
 * Skill Source 响应对象，用于展示来源同步边界、适配器类型和最近扫描状态。
 */
@Data
public class AdminSkillSourceRespVO {
    /** 来源 ID。 */
    private Long id;
    /** 来源唯一标识。 */
    private String sourceKey;
    /** 来源名称。 */
    private String name;
    /** 来源类型。 */
    private String sourceType;
    /** 仓库地址。 */
    private String repoUrl;
    /** 分支或标签。 */
    private String branchOrTag;
    /** 当前目标 commit。 */
    private String currentCommitSha;
    /** 最近远端 commit。 */
    private String latestCommitSha;
    /** manifest 类型。 */
    private String manifestType;
    /** manifest 相对路径。 */
    private String manifestPath;
    /** 适配器类型。 */
    private String adapterType;
    /** 最近扫描状态。 */
    private String scanStatus;
    /** 最近扫描报告 ID。 */
    private Long lastScanReportId;
}
