package com.ai.gateway.module.system.permission.service;

import java.util.List;

/**
 * 实时授权查询服务，是认证响应与 Sa-Token 鉴权的数据真相来源。
 */
public interface SystemAuthorizationQueryService {
    /** 获取启用角色编码。 */
    List<String> getEnabledRoleCodes(Long userId);

    /** 获取启用角色贡献的权限并集。 */
    List<String> getPermissionCodes(Long userId);
}
