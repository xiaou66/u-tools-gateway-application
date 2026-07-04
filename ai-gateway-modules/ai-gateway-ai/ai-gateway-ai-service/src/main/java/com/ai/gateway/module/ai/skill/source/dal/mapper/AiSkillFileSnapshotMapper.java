package com.ai.gateway.module.ai.skill.source.dal.mapper;

import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillFileSnapshotDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * Skill 文件快照 Mapper，承载 manifest 文件清单查询。
 */
@Mapper
public interface AiSkillFileSnapshotMapper extends BaseMapper<AiSkillFileSnapshotDO> {
    /** 查询快照下全部文件，diff 展示必须基于同一个目录快照内的文件清单。 */
    default List<AiSkillFileSnapshotDO> selectListBySnapshotId(Long snapshotId) {
        return selectList(new LambdaQueryWrapper<AiSkillFileSnapshotDO>()
                .eq(AiSkillFileSnapshotDO::getSnapshotId, snapshotId)
                .orderByAsc(AiSkillFileSnapshotDO::getRelativePath));
    }
}
