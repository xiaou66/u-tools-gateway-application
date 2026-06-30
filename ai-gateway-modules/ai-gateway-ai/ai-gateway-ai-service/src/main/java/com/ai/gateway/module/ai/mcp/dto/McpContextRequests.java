package com.ai.gateway.module.ai.mcp.dto;

import lombok.Data;

/**
 * MCP 只读上下文工具请求模型集合。
 *
 * <p>这些请求对象面向外部 MCP 客户端，使用 projectKey、scenarioKey 和 capabilityKey，
 * 不暴露数据库主键，避免客户端绑定内部存储实现。</p>
 */
public final class McpContextRequests {

    private McpContextRequests() {
    }

    /**
     * 列出项目请求。
     */
    @Data
    public static class ListProjectsRequest {
        /**
         * 客户端类型，例如 codex 或 claude-code。
         */
        private String clientType;
    }

    /**
     * 列出场景请求。
     */
    @Data
    public static class ListScenariosRequest {
        /**
         * 项目唯一标识。
         */
        private String projectKey;

        /**
         * 客户端类型，例如 codex 或 claude-code。
         */
        private String clientType;
    }

    /**
     * 准备任务上下文请求。
     */
    @Data
    public static class PrepareTaskContextRequest {
        /**
         * 项目唯一标识。
         */
        private String projectKey;

        /**
         * 用户任务描述。
         */
        private String task;

        /**
         * 客户端类型，例如 codex 或 claude-code。
         */
        private String clientType;

        /**
         * 显式场景 key，为空时使用项目默认场景。
         */
        private String explicitScenarioKey;
    }

    /**
     * 推荐能力请求。
     */
    @Data
    public static class RecommendCapabilitiesRequest {
        /**
         * 项目唯一标识。
         */
        private String projectKey;

        /**
         * 用户任务描述，第一版不做语义推荐，仅写入审计摘要。
         */
        private String task;

        /**
         * 客户端类型，例如 codex 或 claude-code。
         */
        private String clientType;

        /**
         * 显式场景 key，为空时使用项目默认场景。
         */
        private String explicitScenarioKey;
    }

    /**
     * 获取能力上下文请求。
     */
    @Data
    public static class GetCapabilityContextRequest {
        /**
         * 能力唯一标识。
         */
        private String capabilityKey;

        /**
         * 客户端类型，例如 codex 或 claude-code。
         */
        private String clientType;
    }
}
