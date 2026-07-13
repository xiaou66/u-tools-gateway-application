package com.ai.gateway.module.system.permission.dal.mapper;

import com.ai.gateway.module.system.permission.dal.dataobject.SystemRolePermissionDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 角色权限关系 Mapper，作为角色授权集合持久化入口。
 */
@Mapper
public interface SystemRolePermissionMapper extends BaseMapper<SystemRolePermissionDO> {
    /** 删除角色全部权限关系。 */
    @Delete("DELETE FROM system_role_permission WHERE role_id = #{roleId}")
    int deleteByRoleId(Long roleId);

    /** 查询角色当前权限 ID。 */
    @Select("SELECT permission_id FROM system_role_permission WHERE role_id = #{roleId} ORDER BY permission_id")
    List<Long> selectPermissionIdsByRoleId(Long roleId);
}
