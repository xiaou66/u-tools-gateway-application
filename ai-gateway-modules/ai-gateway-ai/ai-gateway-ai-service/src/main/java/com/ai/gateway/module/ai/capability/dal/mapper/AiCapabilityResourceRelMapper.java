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
}
