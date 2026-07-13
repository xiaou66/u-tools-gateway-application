package com.ai.gateway.module.system.user.dal.mapper;

import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Param;

/**
 * 系统用户 Mapper，提供按规范化用户名读取真实身份的数据库边界。
 */
@Mapper
public interface SystemUserMapper extends BaseMapper<SystemUserDO> {
    /**
     * 获取超级管理员保底规则专用事务锁，序列化所有可能减少启用超管数量的操作。
     */
    @Select("SELECT 1 FROM pg_advisory_xact_lock(hashtext('ai-gateway'), hashtext('system.super-admin-guard'))")
    Long acquireSuperAdminGuardLock();

    /**
     * 原子推进用户授权版本，旧版本不匹配时不修改任何记录。
     */
    @Update("""
            UPDATE \"system_user\"
            SET authorization_version = authorization_version + 1, update_time = CURRENT_TIMESTAMP
            WHERE id = #{userId} AND authorization_version = #{expectedVersion}
            """)
    int advanceAuthorizationVersion(@Param("userId") Long userId,
                                    @Param("expectedVersion") Integer expectedVersion);

    /**
     * 获取引导初始化专用的 PostgreSQL 事务级互斥锁。
     *
     * <p>双键由稳定业务命名散列得到；锁随当前事务结束自动释放，不依赖进程内状态。</p>
     */
    @Select("SELECT 1 FROM pg_advisory_xact_lock(hashtext('ai-gateway'), hashtext('system.bootstrap-admin'))")
    Long acquireBootstrapLock();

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
