/*
 * 业务定位：定义自有 MCP Token 创建页可读取的安全配置投影，隔离后台配置详情与敏感字段。
 */
package com.ai.gateway.module.ai.mcp.token.controller.app.vo;

import lombok.Data;

import java.util.List;

/**
 * MCP Token 创建项目选项，仅暴露选择项目和场景所需的最小字段。
 */
@Data
public class AppMcpTokenCreateProjectOptionRespVO {
    /** 项目主键，提交创建 Token 请求时使用。 */
    private Long id;
    /** 项目稳定标识，供界面辨识和诊断选择结果。 */
    private String key;
    /** 项目名称。 */
    private String name;
    /** 项目展示名称。 */
    private String displayName;
    /** 当前项目已绑定且启用的场景选项。 */
    private List<ScenarioOption> scenarios;

    /**
     * MCP Token 创建场景选项，不包含场景配置、描述或能力关系。
     */
    @Data
    public static class ScenarioOption {
        /** 场景主键，提交创建 Token 请求时使用。 */
        private Long id;
        /** 场景稳定标识。 */
        private String key;
        /** 场景名称。 */
        private String name;
    }
}
