package com.ai.gateway.module.system.permission.dal.mapper;

import com.ai.gateway.module.system.permission.dal.dataobject.SystemPermissionDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 系统权限 Mapper，仅为只读目录查询和授权计算提供数据入口。
 */
@Mapper
public interface SystemPermissionMapper extends BaseMapper<SystemPermissionDO> {
    /** 按主键集合查询权限目录项。 */
    default List<SystemPermissionDO> selectByIds(List<Long> permissionIds) {
        if (permissionIds.isEmpty()) {
            return List.of();
        }
        return selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SystemPermissionDO>()
                .in(SystemPermissionDO::getId, permissionIds));
    }

    /** 按固定展示顺序查询完整权限目录。 */
    default List<SystemPermissionDO> selectAllOrdered() {
        return selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SystemPermissionDO>()
                .orderByAsc(SystemPermissionDO::getDisplayOrder));
    }

    /**
     * 查询启用用户所有启用角色贡献的权限并集。
     *
     * @param userId 用户 ID
     * @return 去重且稳定排序的权限码
     */
    @Select("""
            SELECT DISTINCT p.code
            FROM system_permission p
            JOIN system_role_permission rp ON rp.permission_id = p.id
            JOIN system_role r ON r.id = rp.role_id AND r.enabled = TRUE
            JOIN system_user_role ur ON ur.role_id = r.id
            JOIN \"system_user\" u ON u.id = ur.user_id AND u.enabled = TRUE
            WHERE u.id = #{userId}
            ORDER BY p.code
            """)
    List<String> selectCodesByEnabledUserId(Long userId);

}
