package com.ai.gateway.module.system.api.user.event;

/**
 * 系统用户禁用事件，供其他业务域同步撤销该用户持有的机器凭据。
 *
 */
public final class SystemUserDisabledEvent {
    /** 被禁用用户 ID。 */
    private final Long userId;
    /** 操作者用户 ID。 */
    private final Long operatorUserId;
    /** 同步监听器回填的受影响 MCP Token 数量。 */
    private Long affectedTokenCount;

    /** 创建等待同步处理结果的用户禁用事件。 */
    public SystemUserDisabledEvent(Long userId, Long operatorUserId) {
        this.userId = userId;
        this.operatorUserId = operatorUserId;
    }

    /** 返回被禁用用户 ID。 */
    public Long userId() {
        return userId;
    }

    /** 返回操作者用户 ID。 */
    public Long operatorUserId() {
        return operatorUserId;
    }

    /** Task 3 同步监听器在完成 MCP Token 禁用后回填影响数量。 */
    public void reportAffectedTokenCount(long count) {
        if (count < 0) {
            throw new IllegalArgumentException("受影响 MCP Token 数量不能为负数");
        }
        affectedTokenCount = count;
    }

    /**
     * 返回同步处理结果；未回填说明跨模块事务契约未完成，必须中止用户禁用。
     */
    public long affectedTokenCount() {
        if (affectedTokenCount == null) {
            throw new IllegalStateException("用户禁用事件缺少 MCP Token 处理结果");
        }
        return affectedTokenCount;
    }
}
