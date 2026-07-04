package com.ai.gateway.module.ai.skill.source.dal.mapper;

import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillEntryDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Optional;

/**
 * Skill 条目 Mapper，承载来源内 Skill 目录索引查询。
 */
@Mapper
public interface AiSkillEntryMapper extends BaseMapper<AiSkillEntryDO> {
    /** 按来源查询全部 Skill 条目，更新检查需要用它和远端构建结果做 key 对齐。 */
    default List<AiSkillEntryDO> selectListBySourceId(Long sourceId) {
        return selectList(new LambdaQueryWrapper<AiSkillEntryDO>()
                .eq(AiSkillEntryDO::getSourceId, sourceId)
                .orderByAsc(AiSkillEntryDO::getEntryKey));
    }

    /** 按来源和 entryKey 查询单个条目，避免不同仓库下同名 Skill 互相影响。 */
    default Optional<AiSkillEntryDO> selectBySourceIdAndEntryKey(Long sourceId, String entryKey) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<AiSkillEntryDO>()
                .eq(AiSkillEntryDO::getSourceId, sourceId)
                .eq(AiSkillEntryDO::getEntryKey, entryKey)));
    }
}
