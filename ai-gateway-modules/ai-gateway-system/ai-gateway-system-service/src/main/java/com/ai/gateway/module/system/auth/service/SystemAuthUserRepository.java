package com.ai.gateway.module.system.auth.service;

import com.ai.gateway.module.system.permission.service.SystemAuthorizationQueryService;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import com.ai.gateway.module.system.user.dal.mapper.SystemUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 认证身份仓库，将用户持久化和实时授权读取组合为单一认证边界。
 */
@Repository
@RequiredArgsConstructor
public class SystemAuthUserRepository {
    /** 用户 Mapper。 */
    private final SystemUserMapper userMapper;
    /** 实时授权查询服务。 */
    private final SystemAuthorizationQueryService authorizationQueryService;

    /** 按规范化用户名读取用户。 */
    public SystemUserDO findByNormalizedUsername(String username) {
        return userMapper.selectByNormalizedUsername(username);
    }

    /** 按主键读取用户。 */
    public SystemUserDO findById(Long userId) {
        return userMapper.selectById(userId);
    }

    /** 更新认证相关用户状态。 */
    public void update(SystemUserDO user) {
        userMapper.updateById(user);
    }

    /** 获取当前启用角色编码。 */
    public List<String> getEnabledRoleCodes(Long userId) {
        return authorizationQueryService.getEnabledRoleCodes(userId);
    }

    /** 获取实时权限并集。 */
    public List<String> getPermissionCodes(Long userId) {
        return authorizationQueryService.getPermissionCodes(userId);
    }
}
