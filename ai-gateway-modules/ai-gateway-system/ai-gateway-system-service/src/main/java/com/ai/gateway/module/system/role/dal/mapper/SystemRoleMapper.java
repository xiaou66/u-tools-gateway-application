package com.ai.gateway.module.system.role.dal.mapper;

import com.ai.gateway.module.system.role.dal.dataobject.SystemRoleDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统角色 Mapper，提供稳定角色编码查询供引导与授权服务复用。
 */
@Mapper
public interface SystemRoleMapper extends BaseMapper<SystemRoleDO> {
    /**
     * 查询启用用户通过启用角色获得的角色编码。
     *
     * @param userId 用户 ID
     * @return 去重且稳定排序的角色编码
     */
    @Select("""
            SELECT DISTINCT r.code
            FROM system_role r
            JOIN system_user_role ur ON ur.role_id = r.id
            JOIN \"system_user\" u ON u.id = ur.user_id
            WHERE u.id = #{userId} AND u.enabled = TRUE AND r.enabled = TRUE
            ORDER BY r.code
            """)
    List<String> selectEnabledCodesByUserId(Long userId);

    /** 查询指定角色主键集合，调用方负责校验数量完整性。 */
    default List<SystemRoleDO> selectByIds(List<Long> roleIds) {
        if (roleIds.isEmpty()) {
            return List.of();
        }
        return selectList(new LambdaQueryWrapper<SystemRoleDO>().in(SystemRoleDO::getId, roleIds));
    }

    /** 统计启用且拥有指定角色的用户数。 */
    @Select("""
            SELECT COUNT(DISTINCT u.id)
            FROM \"system_user\" u
            JOIN system_user_role ur ON ur.user_id = u.id
            JOIN system_role r ON r.id = ur.role_id
            WHERE u.enabled = TRUE AND r.normalized_code = #{normalizedCode}
            """)
    long countEnabledUsersByRoleCode(String normalizedCode);

    /** 判断用户是否拥有指定角色，不要求角色当前启用。 */
    @Select("""
            SELECT COUNT(*) > 0
            FROM system_user_role ur
            JOIN system_role r ON r.id = ur.role_id
            WHERE ur.user_id = #{userId} AND r.normalized_code = #{normalizedCode}
            """)
    boolean existsUserRole(@Param("userId") Long userId,
                           @Param("normalizedCode") String normalizedCode);

    /** 原子推进角色授权版本。 */
    @Update("""
            UPDATE system_role
            SET authorization_version = authorization_version + 1, update_time = CURRENT_TIMESTAMP
            WHERE id = #{roleId} AND authorization_version = #{expectedVersion}
            """)
    int advanceAuthorizationVersion(@Param("roleId") Long roleId,
                                    @Param("expectedVersion") Integer expectedVersion);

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
