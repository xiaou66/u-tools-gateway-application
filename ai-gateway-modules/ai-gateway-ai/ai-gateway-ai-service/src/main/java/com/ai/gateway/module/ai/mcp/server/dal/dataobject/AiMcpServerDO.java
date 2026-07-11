package com.ai.gateway.module.ai.mcp.server.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 外部 MCP Server 配置实体，保存 Gateway 代理调用外部 MCP 所需的连接元数据。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_mcp_server")
public class AiMcpServerDO extends BaseDO {
    /** Server 主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** Server 稳定标识，同时作为聚合工具命名空间。 */
    private String key;

    /** Server 展示名称，用于后台列表和能力绑定抽屉。 */
    private String name;

    /** MCP 传输方式，第一版仅远程 transport 进入执行链路。 */
    private String transport;

    /** 远程 MCP 入口地址，stdio 预留配置可为空。 */
    private String endpoint;

    /** 非敏感连接配置 JSON，例如超时、协议兼容选项。 */
    private String configJson;

    /** 服务级凭证 JSON，v0.1 原样保存，但不允许通过查询、日志或审计回显。 */
    private String encryptedCredentialJson;

    /** Server 默认风险等级，工具同步时可继承该风险。 */
    private String riskLevel;

    /** 连接配置版本，变化后用于废弃仍持有旧 Endpoint 或凭证的远程会话。 */
    private Long configVersion;

    /** 启用状态，禁用后其下工具不进入运行态暴露。 */
    private Integer status;

    /** 最近一次 tools/list 同步时间。 */
    private LocalDateTime lastSyncTime;

    /** 最近一次同步状态，用于后台展示同步是否成功。 */
    private String lastSyncStatus;

    /** 最近一次同步错误摘要，不保存外部凭证或完整敏感响应。 */
    private String lastSyncError;
}
