package com.ai.gateway.module.ai.skill.source.dal.mapper;

import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiInstalledSkillDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 运行态 Skill Mapper，承载任务上下文可用 Skill 查询。
 */
@Mapper
public interface AiInstalledSkillMapper extends BaseMapper<AiInstalledSkillDO> {
    /** 查询启用的运行态 Skill，Runtime Manifest 第一版按全局启用集合下发。 */
    default List<AiInstalledSkillDO> selectEnabledList() {
        return selectList(new LambdaQueryWrapper<AiInstalledSkillDO>()
                .eq(AiInstalledSkillDO::getStatus, 1)
                .orderByAsc(AiInstalledSkillDO::getSkillKey));
    }
}
