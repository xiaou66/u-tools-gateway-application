package com.ai.gateway.module.ai.skill.source.dal.mapper;

import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillUpdateCheckDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * Skill 更新检查 Mapper，承载远端扫描审计记录查询。
 */
@Mapper
public interface AiSkillUpdateCheckMapper extends BaseMapper<AiSkillUpdateCheckDO> {
}
