package com.ai.gateway.module.ai.skill.source.dal.mapper;

import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillDraftFileDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Optional;

/**
 * Skill 草稿文件 Mapper，承载自建 Skill 文件级操作查询。
 */
@Mapper
public interface AiSkillDraftFileMapper extends BaseMapper<AiSkillDraftFileDO> {
    /** 查询草稿下全部文件操作，发布时按路径合成新的 Skill 目录快照。 */
    default List<AiSkillDraftFileDO> selectListByDraftId(Long draftId) {
        return selectList(new LambdaQueryWrapper<AiSkillDraftFileDO>()
                .eq(AiSkillDraftFileDO::getDraftId, draftId)
                .orderByAsc(AiSkillDraftFileDO::getRelativePath));
    }

    /** 按草稿和路径定位文件操作，支持 Monaco 保存同一文件时幂等覆盖。 */
    default Optional<AiSkillDraftFileDO> selectByDraftIdAndPath(Long draftId, String relativePath) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<AiSkillDraftFileDO>()
                .eq(AiSkillDraftFileDO::getDraftId, draftId)
                .eq(AiSkillDraftFileDO::getRelativePath, relativePath)));
    }

    /** 删除草稿中的单个文件操作，用于用户撤销某个路径的未发布修改。 */
    default int deleteByDraftIdAndPath(Long draftId, String relativePath) {
        return delete(new LambdaQueryWrapper<AiSkillDraftFileDO>()
                .eq(AiSkillDraftFileDO::getDraftId, draftId)
                .eq(AiSkillDraftFileDO::getRelativePath, relativePath));
    }
}
