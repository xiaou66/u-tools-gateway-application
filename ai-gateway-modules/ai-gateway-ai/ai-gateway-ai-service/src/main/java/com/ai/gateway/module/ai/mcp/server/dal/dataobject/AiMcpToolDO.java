package com.ai.gateway.module.ai.mcp.server.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 外部 MCP Tool 快照实体，保存手动同步 tools/list 后的稳定工具元数据。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_mcp_tool")
public class AiMcpToolDO extends BaseDO {
    /** 工具快照主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属外部 MCP Server ID。 */
    private Long serverId;

    /** 外部 MCP 原始工具名。 */
    private String name;

    /** Gateway 对外暴露的工具名，格式为 serverKey.toolName。 */
    private String exposedName;

    /** 工具展示名称，远端未提供时可为空。 */
    private String displayName;

    /** 工具说明，用于 MCP tools/list 描述和后台查看。 */
    private String description;

    /** 外部 MCP 工具输入 schema JSON，用于调用前校验和 tools/list 暴露。 */
    private String inputSchemaJson;

    /** 工具风险等级，第一版默认继承 Server 风险等级。 */
    private String riskLevel;

    /** 启用状态，禁用或移除后不进入运行态暴露。 */
    private Integer status;

    /** 同步状态，区分当前可用、远端移除或存在诊断问题。 */
    private String syncState;

    /** 最近一次同步到该工具的时间。 */
    private LocalDateTime lastSyncTime;
}
