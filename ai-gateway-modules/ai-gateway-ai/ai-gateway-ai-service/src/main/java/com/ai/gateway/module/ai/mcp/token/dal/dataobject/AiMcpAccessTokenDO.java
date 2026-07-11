package com.ai.gateway.module.ai.mcp.token.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户 MCP Access Token 实体，保存访问 Gateway MCP 的令牌元数据和哈希。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_mcp_access_token")
public class AiMcpAccessTokenDO extends BaseDO {
    /** Token 主键，用于审计关联。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** Token 所属用户 ID，管理员也使用自己的用户身份创建 Token。 */
    private Long userId;

    /** Token 展示名称，用于用户区分不同客户端或机器。 */
    private String name;

    /** Token 不可逆哈希，服务端不保存明文。 */
    private String tokenHash;

    /** Token 绑定项目 ID，运行时只能访问该项目上下文。 */
    private Long projectId;

    /** Token 可选绑定场景 ID，为空时使用项目默认场景。 */
    private Long scenarioId;

    /** Token 状态，禁用或删除后立即拒绝新的 MCP 请求。 */
    private Integer status;

    /** Token 过期时间，第一版默认空表示永久有效。 */
    private LocalDateTime expiresAt;

    /** 最近一次使用时间，用于用户识别闲置 Token。 */
    private LocalDateTime lastUsedTime;

    /** 最近一次使用 IP，只保存来源摘要，不包含 Token 明文。 */
    private String lastUsedIp;
}
