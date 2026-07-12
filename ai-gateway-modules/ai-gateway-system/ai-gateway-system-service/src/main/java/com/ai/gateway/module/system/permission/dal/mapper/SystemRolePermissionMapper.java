package com.ai.gateway.module.system.permission.dal.mapper;

import com.ai.gateway.module.system.permission.dal.dataobject.SystemRolePermissionDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色权限关系 Mapper，作为角色授权集合持久化入口。
 */
@Mapper
public interface SystemRolePermissionMapper extends BaseMapper<SystemRolePermissionDO> {
}
