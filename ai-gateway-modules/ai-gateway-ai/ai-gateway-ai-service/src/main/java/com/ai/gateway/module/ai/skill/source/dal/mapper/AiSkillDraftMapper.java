package com.ai.gateway.module.ai.skill.source.dal.mapper;

import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillDraftDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.Optional;

/**
 * Skill 草稿 Mapper，承载自建 Skill 未发布目录编辑查询。
 */
@Mapper
public interface AiSkillDraftMapper extends BaseMapper<AiSkillDraftDO> {
    /** 查询运行态 Skill 的活跃草稿，避免同一个自建 Skill 同时存在多个可发布编辑分支。 */
    default Optional<AiSkillDraftDO> selectActiveByInstalledSkillId(Long installedSkillId) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<AiSkillDraftDO>()
                .eq(AiSkillDraftDO::getInstalledSkillId, installedSkillId)
                .eq(AiSkillDraftDO::getDraftStatus, "DRAFT")));
    }
}
