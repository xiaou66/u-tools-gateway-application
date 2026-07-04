package com.ai.gateway.module.ai.common.enums;

/**
 * AI 能力资源类型常量，定义能力包可绑定的资源类型。
 */
public interface AiCapabilityTypeConstants {
    /** Skill 能力资源类型，当前只允许绑定 InstalledSkill，不再指向旧 ai_skill 表。 */
    String SKILL = "SKILL";

    /** HTTP 工具资源，后续指向 ai_tool 中的 HTTP_PROXY 工具。 */
    String HTTP_TOOL = "HTTP_TOOL";

    /** MCP Server 资源，表示授权整个 MCP Server。 */
    String MCP_SERVER = "MCP_SERVER";

    /** MCP Tool 资源，表示只授权 MCP Server 下的指定工具。 */
    String MCP_TOOL = "MCP_TOOL";
}
