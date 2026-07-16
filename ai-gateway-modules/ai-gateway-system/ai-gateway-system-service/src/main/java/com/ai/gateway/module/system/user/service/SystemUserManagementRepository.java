package com.ai.gateway.module.system.user.service;

import com.ai.gateway.module.system.api.user.event.SystemUserDisabledEvent;
import com.ai.gateway.module.system.role.dal.dataobject.SystemRoleDO;
import com.ai.gateway.module.system.role.dal.mapper.SystemRoleMapper;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserRoleDO;
import com.ai.gateway.module.system.user.dal.mapper.SystemUserMapper;
import com.ai.gateway.module.system.user.dal.mapper.SystemUserRoleMapper;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserPageReqVO;
import com.ai.gateway.module.system.user.controller.admin.vo.SystemUserOptionPageReqVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 用户管理事务仓库，集中用户、角色关系与同步领域事件的持久化协作。
 */
@Repository
@RequiredArgsConstructor
public class SystemUserManagementRepository {
    /** 用户 Mapper。 */
    private final SystemUserMapper userMapper;
    /** 用户角色 Mapper。 */
    private final SystemUserRoleMapper userRoleMapper;
    /** 角色 Mapper。 */
    private final SystemRoleMapper roleMapper;
    /** 同步事件发布器通过 setter 注入，避免构造器承担过多持久化协作者。 */
    private ApplicationEventPublisher eventPublisher;

    /** 注入同步领域事件发布器。 */
    @org.springframework.beans.factory.annotation.Autowired
    public void setEventPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    /** 查询规范化用户名是否已存在。 */
    public SystemUserDO findByNormalizedUsername(String username) {
        return userMapper.selectByNormalizedUsername(username);
    }

    /** 按主键读取用户。 */
    public SystemUserDO findUser(Long userId) {
        return userMapper.selectById(userId);
    }

    /** 插入用户并返回主键。 */
    public Long insertUser(SystemUserDO user) {
        userMapper.insert(user);
        return user.getId();
    }

    /** 更新用户资料或状态。 */
    public void updateUser(SystemUserDO user) {
        userMapper.updateById(user);
    }

    /** 分页读取用户实体。 */
    public Page<SystemUserDO> pageUsers(SystemUserPageReqVO req) {
        LambdaQueryWrapper<SystemUserDO> query = new LambdaQueryWrapper<SystemUserDO>()
                .eq(req.getEnabled() != null, SystemUserDO::getEnabled, req.getEnabled())
                .and(req.getKeyword() != null && !req.getKeyword().isBlank(), wrapper -> wrapper
                        .like(SystemUserDO::getUsername, req.getKeyword())
                        .or().like(SystemUserDO::getDisplayName, req.getKeyword()))
                .orderByDesc(SystemUserDO::getCreateTime);
        return userMapper.selectPage(new Page<>(req.getPageNo(), req.getPageSize()), query);
    }

    /** 分页读取用于受控下拉的全部用户，不附加启用状态语义。 */
    public Page<SystemUserDO> pageUserOptions(SystemUserOptionPageReqVO req) {
        LambdaQueryWrapper<SystemUserDO> query = new LambdaQueryWrapper<SystemUserDO>()
                .and(req.getKeyword() != null && !req.getKeyword().isBlank(), wrapper -> wrapper
                        .like(SystemUserDO::getUsername, req.getKeyword())
                        .or().like(SystemUserDO::getDisplayName, req.getKeyword()))
                .orderByDesc(SystemUserDO::getCreateTime)
                .orderByDesc(SystemUserDO::getId);
        return userMapper.selectPage(new Page<>(req.getPageNo(), req.getPageSize()), query);
    }

    /** 查询用户当前角色主键。 */
    public List<Long> findRoleIds(Long userId) {
        return userRoleMapper.selectRoleIdsByUserId(userId);
    }

    /** 查询完整角色集合。 */
    public List<SystemRoleDO> findRoles(List<Long> roleIds) {
        return roleMapper.selectByIds(roleIds);
    }

    /** 查询用户当前完整角色集合，供授权变更前快照使用。 */
    public List<SystemRoleDO> findRolesByUserId(Long userId) {
        return findRoles(findRoleIds(userId));
    }

    /** 判断用户是否拥有角色。 */
    public boolean hasRole(Long userId, String normalizedCode) {
        return roleMapper.existsUserRole(userId, normalizedCode);
    }

    /** 统计启用且拥有指定角色的用户数。 */
    public long countEnabledUsersWithRole(String normalizedCode) {
        return roleMapper.countEnabledUsersByRoleCode(normalizedCode);
    }

    /** 获取超级管理员保底事务锁。 */
    public void acquireSuperAdminGuardLock() {
        userMapper.acquireSuperAdminGuardLock();
    }

    /**
     * 整体替换角色集合；调用方必须先完成版本抢占或处于新用户创建事务。
     */
    public void replaceUserRoles(Long userId, List<Long> roleIds) {
        userRoleMapper.deleteByUserId(userId);
        roleIds.stream().distinct().forEach(roleId -> userRoleMapper.insert(relation(userId, roleId)));
    }

    /** 原子推进授权版本。 */
    public boolean advanceAuthorizationVersion(Long userId, Integer expectedVersion) {
        return userMapper.advanceAuthorizationVersion(userId, expectedVersion) == 1;
    }

    /** 同步发布用户禁用事件，监听异常沿调用栈抛出并触发事务回滚。 */
    public long publishUserDisabled(Long userId, Long operatorUserId) {
        SystemUserDisabledEvent event = new SystemUserDisabledEvent(userId, operatorUserId);
        eventPublisher.publishEvent(event);
        return event.affectedTokenCount();
    }

    /** 构造单条用户角色关系供集合替换事务批次使用。 */
    private SystemUserRoleDO relation(Long userId, Long roleId) {
        SystemUserRoleDO relation = new SystemUserRoleDO();
        relation.setUserId(userId);
        relation.setRoleId(roleId);
        return relation;
    }
}
