package com.ai.gateway.module.system.permission.support;

import cn.dev33.satoken.stp.StpInterface;
import com.ai.gateway.module.system.permission.service.SystemAuthorizationQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Sa-Token 权限数据源，每次校验均读取当前数据库状态，不保存授权快照。
 */
@Component
@RequiredArgsConstructor
public class SystemStpInterface implements StpInterface {
    /** 实时授权查询服务。 */
    private final SystemAuthorizationQueryService authorizationQueryService;

    /** 返回当前用户的数据库权限并集。 */
    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return authorizationQueryService.getPermissionCodes(parseUserId(loginId));
    }

    /** 返回当前用户的启用角色编码。 */
    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return authorizationQueryService.getEnabledRoleCodes(parseUserId(loginId));
    }

    /** loginId 由认证服务固定写入 Long 主键，这里只执行明确的字符串转换。 */
    private Long parseUserId(Object loginId) {
        return Long.valueOf(loginId.toString());
    }
}
