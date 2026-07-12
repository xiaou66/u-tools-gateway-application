package com.ai.gateway.module.system.permission.dal.mapper;

import com.ai.gateway.module.system.permission.dal.dataobject.SystemPermissionDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统权限 Mapper，仅为只读目录查询和授权计算提供数据入口。
 */
@Mapper
public interface SystemPermissionMapper extends BaseMapper<SystemPermissionDO> {
}
