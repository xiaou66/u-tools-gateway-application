package com.ai.gateway.module.ai.skill.source.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Skill 来源实体，记录外部仓库的同步边界、适配器类型和最近扫描状态。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_skill_source")
public class AiSkillSourceDO extends BaseDO {
    /** 来源主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 来源唯一标识，用于生成运行态 Skill key 前缀。 */
    private String sourceKey;
    /** 来源展示名称。 */
    private String name;
    /** 来源类型，第一版主要支持公开 GitHub。 */
    private String sourceType;
    /** GitHub 仓库地址。 */
    private String repoUrl;
    /** 跟踪分支或标签。 */
    private String branchOrTag;
    /** 当前已确认的来源目标 commit，不代表所有运行态 Skill 都已应用。 */
    private String currentCommitSha;
    /** 最近一次检查到的远端 commit。 */
    private String latestCommitSha;
    /** manifest 类型，用于解释本次导入采用的协议来源。 */
    private String manifestType;
    /** manifest 相对仓库根目录路径，无 manifest 时为空。 */
    private String manifestPath;
    /** 适配器类型，决定如何发现 SkillPathSpec。 */
    private String adapterType;
    /** 来源扫描状态，区分成功、警告、无有效 Entry 和检查失败。 */
    private String scanStatus;
    /** 最近一次扫描报告 ID，用于后台展示诊断详情。 */
    private Long lastScanReportId;
    /** 最近检查时间。 */
    private java.time.LocalDateTime lastCheckedAt;
    /** 状态，1 启用，0 禁用。 */
    private Integer status;
}
