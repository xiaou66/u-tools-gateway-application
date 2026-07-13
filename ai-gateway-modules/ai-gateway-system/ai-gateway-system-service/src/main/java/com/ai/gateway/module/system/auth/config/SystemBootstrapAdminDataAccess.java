package com.ai.gateway.module.system.auth.config;

import com.ai.gateway.module.system.role.dal.dataobject.SystemRoleDO;
import com.ai.gateway.module.system.role.dal.mapper.SystemRoleMapper;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserRoleDO;
import com.ai.gateway.module.system.user.dal.mapper.SystemUserMapper;
import com.ai.gateway.module.system.user.dal.mapper.SystemUserRoleMapper;
import org.springframework.stereotype.Component;

/**
 * 引导管理员持久化边界，将空表检测、内置角色解析和两表写入集中在同一职责内。
 */
@Component
public class SystemBootstrapAdminDataAccess {
    /** 用户 Mapper。 */
    private final SystemUserMapper userMapper;
    /** 角色 Mapper。 */
    private final SystemRoleMapper roleMapper;
    /** 用户角色关系 Mapper。 */
    private final SystemUserRoleMapper userRoleMapper;

    /**
     * 创建引导持久化边界。
     *
     * @param userMapper 用户 Mapper
     * @param roleMapper 角色 Mapper
     * @param userRoleMapper 用户角色关系 Mapper
     */
    public SystemBootstrapAdminDataAccess(
            SystemUserMapper userMapper,
            SystemRoleMapper roleMapper,
            SystemUserRoleMapper userRoleMapper) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    /**
     * 返回当前用户总数，非零时引导流程必须立即终止。
     *
     * @return 用户总数
     */
    public long countUsers() {
        return userMapper.selectCount(null);
    }

    /**
     * 获取随当前事务结束自动释放的数据库锁，序列化多实例引导判定。
     */
    public void acquireBootstrapLock() {
        userMapper.acquireBootstrapLock();
    }

    /**
     * 查找迁移预置的内置角色 ID。
     *
     * @param normalizedCode 规范化角色编码
     * @return 角色 ID，不存在时为 null
     */
    public Long findRoleIdByNormalizedCode(String normalizedCode) {
        SystemRoleDO role = roleMapper.selectByNormalizedCode(normalizedCode);
        return role == null ? null : role.getId();
    }

    /**
     * 写入用户及其首个角色关系，外层初始化器事务保证两次写入原子提交。
     *
     * @param user 新用户
     * @param roleId 内置角色 ID
     */
    public void createUserWithRole(SystemUserDO user, Long roleId) {
        userMapper.insert(user);
        SystemUserRoleDO relation = new SystemUserRoleDO();
        relation.setUserId(user.getId());
        relation.setRoleId(roleId);
        userRoleMapper.insert(relation);
    }
}
