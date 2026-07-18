package com.ai.gateway.module.ai.audit.controller.admin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * MCP 审计筛选候选响应。
 *
 * <p>响应只包含可用于筛选的稳定值和安全展示信息；Token 不返回凭证、哈希或
 * 任何可用于重新鉴权的字段。</p>
 */
@Data
public class AdminAiMcpAuditFilterOptionRespVO {

    /** 可直接提交给审计分页接口的稳定值。 */
    private String value;

    /** 面向控制台用户的安全展示标签。 */
    private String label;

    /** 当前资源不存在时标记为历史删除项。 */
    private Boolean deleted;

    /** 该候选最近一次出现在审计日志中的时间。 */
    private LocalDateTime lastSeenAt;
}
