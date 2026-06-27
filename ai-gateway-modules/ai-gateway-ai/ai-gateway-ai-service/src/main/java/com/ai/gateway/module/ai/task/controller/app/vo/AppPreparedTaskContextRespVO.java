package com.ai.gateway.module.ai.task.controller.app.vo;

import lombok.Data;

import java.util.List;

/**
 * App 任务上下文响应，向客户端返回项目、场景、能力、Skill 和安全提示。
 */
@Data
public class AppPreparedTaskContextRespVO {
    /**
     * 项目信息，帮助客户端确认当前上下文来自哪个业务系统。
     */
    private ProjectInfo project;

    /**
     * 场景信息，表示本次任务使用的能力编排入口。
     */
    private ScenarioInfo scenario;

    /**
     * 可直接阅读的 Skill 内容列表。
     */
    private List<SkillInfo> skills;

    /**
     * 默认工作流内容，第一批只返回一个 Workflow Skill。
     */
    private WorkflowInfo workflow;

    /**
     * 可用能力列表，已排除默认策略阻断的高风险能力。
     */
    private List<CapabilityInfo> availableCapabilities;

    /**
     * 被默认策略阻断的能力列表，用于向客户端解释不可用原因。
     */
    private List<BlockedCapabilityInfo> blockedCapabilities;

    /**
     * 客户端执行提示，明确 Gateway 不读取本地源码。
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
