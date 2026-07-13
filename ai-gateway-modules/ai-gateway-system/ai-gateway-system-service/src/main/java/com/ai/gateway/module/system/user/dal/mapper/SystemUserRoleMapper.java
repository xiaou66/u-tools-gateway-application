package com.ai.gateway.module.system.user.dal.mapper;

import com.ai.gateway.module.system.user.dal.dataobject.SystemUserRoleDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户角色关系 Mapper，作为用户授权集合持久化入口。
 */
@Mapper
public interface SystemUserRoleMapper extends BaseMapper<SystemUserRoleDO> {
    /** 查询用户的角色 ID 集合。 */
    @Select("SELECT role_id FROM system_user_role WHERE user_id = #{userId} ORDER BY role_id")
    List<Long> selectRoleIdsByUserId(Long userId);

    /** 删除用户现有角色关系，供集合替换事务使用。 */
    @Delete("DELETE FROM system_user_role WHERE user_id = #{userId}")
    int deleteByUserId(Long userId);

    /** 统计角色关联用户数。 */
    @Select("SELECT COUNT(*) FROM system_user_role WHERE role_id = #{roleId}")
    long countByRoleId(Long roleId);
}
