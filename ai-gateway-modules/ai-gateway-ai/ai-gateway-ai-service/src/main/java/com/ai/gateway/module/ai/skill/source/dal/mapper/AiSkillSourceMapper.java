package com.ai.gateway.module.ai.skill.source.dal.mapper;

import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillSourceDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * Skill 来源 Mapper，承载来源级导入和更新查询。
 */
@Mapper
public interface AiSkillSourceMapper extends BaseMapper<AiSkillSourceDO> {
    /** 查询启用的 Skill Source，后台列表第一版按创建顺序展示全部可用来源。 */
    default List<AiSkillSourceDO> selectEnabledList() {
        return selectList(new LambdaQueryWrapper<AiSkillSourceDO>()
                .eq(AiSkillSourceDO::getStatus, 1)
                .orderByDesc(AiSkillSourceDO::getId));
    }
}
