package com.ai.gateway.module.ai.skill.source.dal.mapper;

import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillSnapshotDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * Skill 快照 Mapper，承载运行态目录版本查询。
 */
@Mapper
public interface AiSkillSnapshotMapper extends BaseMapper<AiSkillSnapshotDO> {
}
