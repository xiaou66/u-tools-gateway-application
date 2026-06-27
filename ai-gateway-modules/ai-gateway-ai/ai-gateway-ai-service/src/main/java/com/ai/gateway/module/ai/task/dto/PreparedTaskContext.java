package com.ai.gateway.module.ai.task.dto;

import lombok.Data;

import java.util.List;

/**
 * 已准备好的任务上下文，是 REST 和未来 MCP tool 共用的运行态结果模型。
 */
@Data
public class PreparedTaskContext {
    /**
     * 项目信息。
     */
    private ProjectInfo project;

    /**
     * 场景信息。
     */
    private ScenarioInfo scenario;

    /**
     * 可阅读 Skill 内容。
     */
    private List<SkillInfo> skills;

    /**
     * 默认 Workflow 内容。
     */
    private WorkflowInfo workflow;

    /**
     * 通过默认策略的能力列表。
     */
    private List<CapabilityInfo> availableCapabilities;

    /**
     * 被默认策略阻断的能力列表。
     */
    private List<BlockedCapabilityInfo> blockedCapabilities;

    /**
     * 客户端执行提示。
     */
    private String instructions;

    /**
     * 项目信息。
     */
    @Data
    public static class ProjectInfo {
        /**
         * 项目唯一标识。
         */
        private String key;

        /**
         * 项目展示名称。
         */
        private String displayName;
    }

    /**
     * 场景信息。
     */
    @Data
    public static class ScenarioInfo {
        /**
         * 场景唯一标识。
         */
        private String key;

        /**
         * 场景名称。
         */
        private String name;
    }

    /**
     * Skill 内容信息。
     */
    @Data
    public static class SkillInfo {
        /**
         * Skill 唯一标识。
         */
        private String key;

        /**
         * Skill 版本。
         */
        private String version;

        /**
         * Skill 正文。
         */
        private String content;
    }

    /**
     * Workflow 内容信息。
     */
    @Data
    public static class WorkflowInfo {
        /**
         * Workflow Skill 唯一标识。
         */
        private String key;

        /**
         * Workflow 正文。
         */
        private String content;
    }

    /**
     * 可用能力信息。
     */
    @Data
    public static class CapabilityInfo {
        /**
         * 能力唯一标识。
         */
        private String key;

        /**
         * 能力名称。
         */
        private String name;

        /**
         * 能力类型。
         */
        private String type;

        /**
         * 风险等级。
         */
        private String riskLevel;
    }

    /**
     * 被阻断能力信息。
     */
    @Data
    public static class BlockedCapabilityInfo {
        /**
         * 能力唯一标识。
         */
        private String key;

        /**
         * 能力名称。
         */
        private String name;

        /**
         * 风险等级。
         */
        private String riskLevel;

        /**
         * 阻断原因。
         */
        private String reason;
    }
}
