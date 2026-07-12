package com.ai.gateway.module.system.user.dal.mapper;

import com.ai.gateway.module.system.user.dal.dataobject.SystemUserRoleDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户角色关系 Mapper，作为用户授权集合持久化入口。
 */
@Mapper
public interface SystemUserRoleMapper extends BaseMapper<SystemUserRoleDO> {
}
