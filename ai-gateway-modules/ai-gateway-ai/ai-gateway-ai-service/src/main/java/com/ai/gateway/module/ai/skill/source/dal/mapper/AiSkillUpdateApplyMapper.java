package com.ai.gateway.module.ai.skill.source.dal.mapper;

import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillUpdateApplyDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * Skill 更新应用 Mapper，承载应用和回退审计记录查询。
 */
@Mapper
public interface AiSkillUpdateApplyMapper extends BaseMapper<AiSkillUpdateApplyDO> {
}
