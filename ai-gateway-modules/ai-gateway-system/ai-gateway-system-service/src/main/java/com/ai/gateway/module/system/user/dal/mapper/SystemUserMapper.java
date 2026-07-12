package com.ai.gateway.module.system.user.dal.mapper;

import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统用户 Mapper，提供按规范化用户名读取真实身份的数据库边界。
 */
@Mapper
public interface SystemUserMapper extends BaseMapper<SystemUserDO> {
    /**
     * 按忽略大小写的规范化用户名查询用户。
     *
     * @param normalizedUsername 规范化用户名
     * @return 用户，不存在时为 null
     */
    default SystemUserDO selectByNormalizedUsername(String normalizedUsername) {
        return selectOne(new LambdaQueryWrapper<SystemUserDO>()
                .eq(SystemUserDO::getNormalizedUsername, normalizedUsername));
    }
}
