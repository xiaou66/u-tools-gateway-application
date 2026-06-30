package com.ai.gateway.module.ai.mcp.dto;

import lombok.Data;

import java.util.List;

/**
 * MCP 只读上下文工具响应模型集合。
 *
 * <p>响应只包含客户端执行任务所需的上下文，不返回数据库主键、审计字段或后台表单字段。</p>
 */
public final class McpContextResponses {

    private McpContextResponses() {
    }

    /**
     * 项目列表响应。
     */
    @Data
    public static class ListProjectsResponse {
        /**
         * 启用项目列表。
         */
        private List<ProjectItem> projects;
    }

    /**
     * 项目条目。
     */
    @Data
    public static class ProjectItem {
        /**
         * 项目唯一标识。
         */
        private String key;

        /**
         * 项目展示名称。
         */
        private String displayName;

        /**
         * 默认场景 key。
         */
        private String defaultScenarioKey;
    }

    /**
     * 场景列表响应。
     */
    @Data
    public static class ListScenariosResponse {
        /**
         * 项目唯一标识。
         */
        private String projectKey;

        /**
         * 场景来源模式，PROJECT_BOUND 或 GLOBAL_FALLBACK。
         */
        private String bindingMode;

        /**
         * 场景列表。
         */
        private List<ScenarioItem> scenarios;
    }

    /**
     * 场景条目。
     */
    @Data
    public static class ScenarioItem {
        /**
         * 场景唯一标识。
         */
        private String key;

        /**
         * 场景名称。
         */
        private String name;

        /**
         * 场景说明。
         */
        private String description;
    }

    /**
     * 能力推荐响应。
     */
    @Data
    public static class RecommendCapabilitiesResponse {
        /**
         * 项目唯一标识。
         */
        private String projectKey;

        /**
         * 场景唯一标识。
         */
        private String scenarioKey;

        /**
         * 可用能力列表。
         */
        private List<CapabilityDecision> availableCapabilities;

        /**
         * 被阻断能力列表。
         */
        private List<CapabilityDecision> blockedCapabilities;
    }

    /**
     * 能力决策条目。
     */
    @Data
    public static class CapabilityDecision {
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
         * 推荐或阻断原因。
         */
        private String reason;
    }

    /**
     * 能力上下文响应。
     */
    @Data
    public static class GetCapabilityContextResponse {
        /**
         * 能力基础信息。
         */
        private CapabilityContext capability;

        /**
         * 可读取 Skill 内容，高风险能力为空列表。
         */
        private List<SkillContext> skills;

        /**
         * 默认 Workflow 内容，高风险能力为空。
         */
        private SkillContext workflow;
    }

    /**
     * 能力上下文。
     */
    @Data
    public static class CapabilityContext {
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
         * 风险解释。
         */
        private String riskExplanation;
    }

    /**
     * Skill 上下文。
     */
    @Data
    public static class SkillContext {
        /**
         * Skill 唯一标识。
         */
        private String key;

        /**
         * Skill 版本。
         */
        private String version;

        /**
         * Skill 内容。
         */
        private String content;
    }
}
