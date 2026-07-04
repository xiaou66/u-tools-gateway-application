package com.ai.gateway.module.ai.skill.source.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * Skill Source 扫描报告实体，保存一次导入或更新检查的完整诊断结果。
 */
@Data
@TableName("ai_skill_source_scan_report")
public class AiSkillSourceScanReportDO {
    /** 扫描报告主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 所属来源 ID。 */
    private Long sourceId;
    /** 本次扫描固定的 commit。 */
    private String commitSha;
    /** 本次使用的适配器类型。 */
    private String adapterType;
    /** 本次识别到的 manifest 类型。 */
    private String manifestType;
    /** manifest 相对仓库根目录路径。 */
    private String manifestPath;
    /** 有效 Entry 数。 */
    private Integer validEntryCount;
    /** 无效 Entry 数。 */
    private Integer invalidEntryCount;
    /** 警告数量。 */
    private Integer warningCount;
    /** 完整诊断 JSON。 */
    private String reportJson;
    /** 创建时间。 */
    private java.time.LocalDateTime createTime;
}
