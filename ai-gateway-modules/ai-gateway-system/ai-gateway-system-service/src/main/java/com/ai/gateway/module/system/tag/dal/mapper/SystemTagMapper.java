package com.ai.gateway.module.system.tag.dal.mapper;

import com.ai.gateway.module.system.tag.dal.dataobject.SystemTagDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.util.CollectionUtils;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 系统标签 Mapper，封装标签字典的按用途查询。
 */
@Mapper
public interface SystemTagMapper extends BaseMapper<SystemTagDO> {
    /**
     * 按名称和用途查询标签。
     *
     * @param name 标签名称
     * @param purpose 标签用途
     * @return 标签
     */
    default Optional<SystemTagDO> selectByNameAndPurpose(String name, String purpose) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<SystemTagDO>()
                .eq(SystemTagDO::getName, name)
                .eq(SystemTagDO::getPurpose, purpose)));
    }

    /**
     * 按用途查询标签列表，供后台标签选择器使用。
     *
     * @param purpose 标签用途
     * @return 标签列表
     */
    default List<SystemTagDO> selectByPurpose(String purpose) {
        return selectList(new LambdaQueryWrapper<SystemTagDO>()
                .eq(SystemTagDO::getPurpose, purpose)
                .orderByAsc(SystemTagDO::getName));
    }

    /**
     * 按 ID 批量查询标签。
     *
     * @param ids 标签 ID 集合
     * @return 标签列表
     */
    default List<SystemTagDO> selectTagsByIds(Collection<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return List.of();
        }
        return selectList(new LambdaQueryWrapper<SystemTagDO>().in(SystemTagDO::getId, ids));
    }
}
