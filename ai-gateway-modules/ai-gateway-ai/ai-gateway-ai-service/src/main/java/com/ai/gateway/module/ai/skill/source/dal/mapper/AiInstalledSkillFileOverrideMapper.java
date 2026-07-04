package com.ai.gateway.module.ai.skill.source.dal.mapper;

import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiInstalledSkillFileOverrideDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Optional;

/**
 * Skill 覆盖文件 Mapper，承载同步 Skill 本地修改查询。
 */
@Mapper
public interface AiInstalledSkillFileOverrideMapper extends BaseMapper<AiInstalledSkillFileOverrideDO> {
    /** 查询运行态 Skill 的全部覆盖文件，Runtime Manifest 需要用它合成最终文件清单。 */
    default List<AiInstalledSkillFileOverrideDO> selectListByInstalledSkillId(Long installedSkillId) {
        return selectList(new LambdaQueryWrapper<AiInstalledSkillFileOverrideDO>()
                .eq(AiInstalledSkillFileOverrideDO::getInstalledSkillId, installedSkillId)
                .orderByAsc(AiInstalledSkillFileOverrideDO::getRelativePath));
    }

    /** 按运行态 Skill 和路径定位覆盖内容，保存时用于决定新增、更新还是删除覆盖。 */
    default Optional<AiInstalledSkillFileOverrideDO> selectByInstalledSkillIdAndPath(
            Long installedSkillId, String relativePath) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<AiInstalledSkillFileOverrideDO>()
                .eq(AiInstalledSkillFileOverrideDO::getInstalledSkillId, installedSkillId)
                .eq(AiInstalledSkillFileOverrideDO::getRelativePath, relativePath)));
    }

    /** 删除单个覆盖文件，内容回到基础快照版本时需要清理本地覆盖记录。 */
    default int deleteByInstalledSkillIdAndPath(Long installedSkillId, String relativePath) {
        return delete(new LambdaQueryWrapper<AiInstalledSkillFileOverrideDO>()
                .eq(AiInstalledSkillFileOverrideDO::getInstalledSkillId, installedSkillId)
                .eq(AiInstalledSkillFileOverrideDO::getRelativePath, relativePath));
    }
}
