package com.ai.gateway.module.system.api.user.event;

/**
 * 系统用户禁用事件，供其他业务域同步撤销该用户持有的机器凭据。
 *
 * @param userId 被禁用用户 ID
 * @param operatorUserId 操作者用户 ID
 */
public record SystemUserDisabledEvent(Long userId, Long operatorUserId) {
}
