package com.ai.gateway.module.ai.skill.source.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 来源扫描报告领域对象，承载 Adapter 发现和快照构建阶段的诊断信息。
 */
@Data
public class SkillSourceScanReport {
    /** 来源 ID，持久化前可为空。 */
    private Long sourceId;
    /** 固定扫描 commit。 */
    private String commitSha;
    /** 适配器类型。 */
    private String adapterType;
    /** manifest 类型。 */
    private String manifestType;
    /** manifest 路径。 */
    private String manifestPath;
    /** 有效 Entry 数量。 */
    private int validEntryCount;
    /** 无效 Entry 数量。 */
    private int invalidEntryCount;
    /** 警告数量。 */
    private int warningCount;
    /** 报告明细，第一版使用可读文本，后续可替换为结构化 JSON。 */
    private List<String> issues = new ArrayList<>();
}
