package com.ai.gateway.module.ai.skill.source.dal.mapper;

import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillExecutionPolicyDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * Skill 执行策略 Mapper，承载本地 Runtime 脚本授权查询。
 */
@Mapper
public interface AiSkillExecutionPolicyMapper extends BaseMapper<AiSkillExecutionPolicyDO> {
}
