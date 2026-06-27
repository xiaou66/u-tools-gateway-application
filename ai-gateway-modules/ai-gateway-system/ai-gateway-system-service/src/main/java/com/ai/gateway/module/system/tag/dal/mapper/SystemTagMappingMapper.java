package com.ai.gateway.module.system.tag.dal.mapper;

import com.ai.gateway.module.system.tag.dal.dataobject.SystemTagMappingDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.util.CollectionUtils;

import java.util.Collection;
import java.util.List;

/**
 * 系统标签映射 Mapper，封装按资源和用途查询标签绑定关系。
 */
@Mapper
public interface SystemTagMappingMapper extends BaseMapper<SystemTagMappingDO> {
    /**
     * 查询单个资源的标签映射。
     *
     * @param module 业务模块
     * @param purpose 标签用途
     * @param refId 资源 ID
     * @return 标签映射列表
     */
    default List<SystemTagMappingDO> selectByRef(String module, String purpose, Long refId) {
        return selectList(baseRefWrapper(module, purpose).eq(SystemTagMappingDO::getRefId, refId));
    }

    /**
     * 批量查询多个资源的标签映射。
     *
     * @param module 业务模块
     * @param purpose 标签用途
     * @param refIds 资源 ID 集合
     * @return 标签映射列表
     */
    default List<SystemTagMappingDO> selectByRefs(String module, String purpose, Collection<Long> refIds) {
        if (CollectionUtils.isEmpty(refIds)) {
            return List.of();
        }
        return selectList(baseRefWrapper(module, purpose).in(SystemTagMappingDO::getRefId, refIds));
    }

    /**
     * 删除某个资源某个用途下的旧标签映射。
     *
     * @param module 业务模块
     * @param purpose 标签用途
     * @param refId 资源 ID
     * @return 删除行数
     */
    default int deleteByRef(String module, String purpose, Long refId) {
        return delete(baseRefWrapper(module, purpose).eq(SystemTagMappingDO::getRefId, refId));
    }

    /**
     * 批量写入或更新标签映射，依赖数据库唯一键保证同一资源标签只保留一条映射。
     *
     * @param mappings 本轮标签映射
     */
    void upsertBatch(@Param("mappings") List<SystemTagMappingDO> mappings);

    /**
     * 删除本轮未命中的旧标签映射，配合 updateKey 实现整体替换。
     *
     * @param module 业务模块
     * @param purpose 标签用途
     * @param refId 资源 ID
     * @param updateKey 本轮更新批次 key
     * @return 删除行数
     */
    default int deleteByRefAndUpdateKeyNot(String module, String purpose, Long refId, String updateKey) {
        return delete(baseRefWrapper(module, purpose)
                .eq(SystemTagMappingDO::getRefId, refId)
                .ne(SystemTagMappingDO::getUpdateKey, updateKey));
    }

    /**
     * 创建资源和用途基础查询条件。
     *
     * @param module 业务模块
     * @param purpose 标签用途
     * @return 查询条件
     */
    private LambdaQueryWrapper<SystemTagMappingDO> baseRefWrapper(String module, String purpose) {
        return new LambdaQueryWrapper<SystemTagMappingDO>()
                .eq(SystemTagMappingDO::getModule, module)
                .eq(SystemTagMappingDO::getPurpose, purpose);
    }
}
