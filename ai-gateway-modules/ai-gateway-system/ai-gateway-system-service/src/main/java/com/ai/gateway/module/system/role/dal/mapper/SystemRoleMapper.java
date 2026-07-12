package com.ai.gateway.module.system.role.dal.mapper;

import com.ai.gateway.module.system.role.dal.dataobject.SystemRoleDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统角色 Mapper，提供稳定角色编码查询供引导与授权服务复用。
 */
@Mapper
public interface SystemRoleMapper extends BaseMapper<SystemRoleDO> {
    /**
     * 按忽略大小写的规范化编码查询角色。
     *
     * @param normalizedCode 规范化角色编码
     * @return 角色，不存在时为 null
     */
    default SystemRoleDO selectByNormalizedCode(String normalizedCode) {
        return selectOne(new LambdaQueryWrapper<SystemRoleDO>()
                .eq(SystemRoleDO::getNormalizedCode, normalizedCode));
    }
}
