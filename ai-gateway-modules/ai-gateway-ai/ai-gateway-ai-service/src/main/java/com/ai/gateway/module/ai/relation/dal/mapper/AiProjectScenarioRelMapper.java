package com.ai.gateway.module.ai.relation.dal.mapper;

import com.ai.gateway.module.ai.relation.dal.dataobject.AiProjectScenarioRelDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Optional;

/**
 * 项目场景关系 Mapper，封装唯一关系查询和幂等解绑需要的删除操作。
 */
@Mapper
public interface AiProjectScenarioRelMapper extends BaseMapper<AiProjectScenarioRelDO> {
    /**
     * 查询项目已绑定的场景关系。
     *
     * @param projectId 项目 ID
     * @return 项目场景关系列表
     */
    default List<AiProjectScenarioRelDO> selectByProjectId(Long projectId) {
        return selectList(new LambdaQueryWrapper<AiProjectScenarioRelDO>()
                .eq(AiProjectScenarioRelDO::getProjectId, projectId));
    }

    /**
     * 查询场景被哪些项目绑定。
     *
     * @param scenarioId 场景 ID
     * @return 项目场景关系列表
     */
    default List<AiProjectScenarioRelDO> selectByScenarioId(Long scenarioId) {
        return selectList(new LambdaQueryWrapper<AiProjectScenarioRelDO>()
                .eq(AiProjectScenarioRelDO::getScenarioId, scenarioId));
    }

    /**
     * 按项目和场景查询唯一绑定关系。
     *
     * @param projectId 项目 ID
     * @param scenarioId 场景 ID
     * @return 唯一关系
     */
    default Optional<AiProjectScenarioRelDO> selectByUnique(Long projectId, Long scenarioId) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<AiProjectScenarioRelDO>()
                .eq(AiProjectScenarioRelDO::getProjectId, projectId)
                .eq(AiProjectScenarioRelDO::getScenarioId, scenarioId)));
    }

    /**
     * 按项目和场景删除绑定关系。
     *
     * @param projectId 项目 ID
     * @param scenarioId 场景 ID
     * @return 删除行数
     */
    default int deleteByUnique(Long projectId, Long scenarioId) {
        return delete(new LambdaQueryWrapper<AiProjectScenarioRelDO>()
                .eq(AiProjectScenarioRelDO::getProjectId, projectId)
                .eq(AiProjectScenarioRelDO::getScenarioId, scenarioId));
    }
}
