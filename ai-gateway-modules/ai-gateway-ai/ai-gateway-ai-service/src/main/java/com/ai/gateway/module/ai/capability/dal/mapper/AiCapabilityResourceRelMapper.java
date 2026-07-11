package com.ai.gateway.module.ai.capability.dal.mapper;

import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityResourceRelDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Optional;

/**
 * AI 能力资源关系 Mapper，封装能力资源绑定、解绑和类型内排序查询。
 */
@Mapper
public interface AiCapabilityResourceRelMapper extends BaseMapper<AiCapabilityResourceRelDO> {
    /** 查询某个能力下的全部资源关系。 */
    default List<AiCapabilityResourceRelDO> selectByCapabilityId(Long capabilityId) {
        return selectList(new LambdaQueryWrapper<AiCapabilityResourceRelDO>()
                .eq(AiCapabilityResourceRelDO::getCapabilityId, capabilityId)
                .orderByAsc(AiCapabilityResourceRelDO::getResourceType)
                .orderByAsc(AiCapabilityResourceRelDO::getPriority)
                .orderByAsc(AiCapabilityResourceRelDO::getId));
    }

    /** 查询某个能力下指定类型的资源关系。 */
    default List<AiCapabilityResourceRelDO> selectByCapabilityIdAndType(Long capabilityId, String resourceType) {
        return selectList(new LambdaQueryWrapper<AiCapabilityResourceRelDO>()
                .eq(AiCapabilityResourceRelDO::getCapabilityId, capabilityId)
                .eq(AiCapabilityResourceRelDO::getResourceType, resourceType)
                .orderByAsc(AiCapabilityResourceRelDO::getPriority)
                .orderByAsc(AiCapabilityResourceRelDO::getId));
    }

    /** 查询单条能力资源关系，用于实时绑定幂等判断。 */
    default Optional<AiCapabilityResourceRelDO> selectOne(Long capabilityId, String resourceType, Long resourceId) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<AiCapabilityResourceRelDO>()
                .eq(AiCapabilityResourceRelDO::getCapabilityId, capabilityId)
                .eq(AiCapabilityResourceRelDO::getResourceType, resourceType)
                .eq(AiCapabilityResourceRelDO::getResourceId, resourceId)));
    }

    /** 删除单条能力资源关系，解绑不存在时由服务层按成功处理。 */
    default int deleteByResource(Long capabilityId, String resourceType, Long resourceId) {
        return delete(new LambdaQueryWrapper<AiCapabilityResourceRelDO>()
                .eq(AiCapabilityResourceRelDO::getCapabilityId, capabilityId)
                .eq(AiCapabilityResourceRelDO::getResourceType, resourceType)
                .eq(AiCapabilityResourceRelDO::getResourceId, resourceId));
    }

    /**
     * 查询指定类型与资源 ID 的全部绑定，用于删除影响统计。
     *
     * @param resourceType 资源类型
     * @param resourceId 资源主键
     * @return 匹配的能力绑定
     */
    default List<AiCapabilityResourceRelDO> selectByResource(String resourceType, Long resourceId) {
        return selectList(new LambdaQueryWrapper<AiCapabilityResourceRelDO>()
                .eq(AiCapabilityResourceRelDO::getResourceType, resourceType)
                .eq(AiCapabilityResourceRelDO::getResourceId, resourceId));
    }

    /**
     * 批量查询指定类型资源的全部绑定；空集合直接返回，避免生成非法 IN SQL。
     *
     * @param resourceType 资源类型
     * @param resourceIds 资源主键集合
     * @return 匹配的能力绑定
     */
    default List<AiCapabilityResourceRelDO> selectByResources(String resourceType, List<Long> resourceIds) {
        if (resourceIds.isEmpty()) {
            return List.of();
        }
        return selectList(new LambdaQueryWrapper<AiCapabilityResourceRelDO>()
                .eq(AiCapabilityResourceRelDO::getResourceType, resourceType)
                .in(AiCapabilityResourceRelDO::getResourceId, resourceIds));
    }

    /**
     * 批量删除指定类型资源的全部绑定；物理删除 Server 时先于资源快照执行。
     *
     * @param resourceType 资源类型
     * @param resourceIds 资源主键集合
     * @return 删除行数
     */
    default int deleteByResourceIds(String resourceType, List<Long> resourceIds) {
        if (resourceIds.isEmpty()) {
            return 0;
        }
        return delete(new LambdaQueryWrapper<AiCapabilityResourceRelDO>()
                .eq(AiCapabilityResourceRelDO::getResourceType, resourceType)
                .in(AiCapabilityResourceRelDO::getResourceId, resourceIds));
    }
}
