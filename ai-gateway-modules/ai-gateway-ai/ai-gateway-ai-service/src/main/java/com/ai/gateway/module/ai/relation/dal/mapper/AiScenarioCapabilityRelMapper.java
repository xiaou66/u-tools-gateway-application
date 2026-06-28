package com.ai.gateway.module.ai.relation.dal.mapper;

import com.ai.gateway.module.ai.relation.dal.dataobject.AiScenarioCapabilityRelDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Optional;

/**
 * 场景能力关系 Mapper，封装运行态按场景加载能力所需的排序查询。
 */
@Mapper
public interface AiScenarioCapabilityRelMapper extends BaseMapper<AiScenarioCapabilityRelDO> {
    /**
     * 查询场景下的能力关系并按优先级排序。
     *
     * @param scenarioId 场景 ID
     * @return 场景能力关系列表
     */
    default List<AiScenarioCapabilityRelDO> selectByScenarioId(Long scenarioId) {
        return selectList(new LambdaQueryWrapper<AiScenarioCapabilityRelDO>()
                .eq(AiScenarioCapabilityRelDO::getScenarioId, scenarioId)
                .orderByAsc(AiScenarioCapabilityRelDO::getPriority)
                .orderByAsc(AiScenarioCapabilityRelDO::getId));
    }

    /**
     * 兼容计划命名，供任务上下文准备流程按场景读取能力关系。
     *
     * @param scenarioId 场景 ID
     * @return 场景能力关系列表
     */
    default List<AiScenarioCapabilityRelDO> selectCapabilityRelsByScenarioId(Long scenarioId) {
        return selectByScenarioId(scenarioId);
    }

    /**
     * 按场景和能力查询唯一绑定关系。
     *
     * @param scenarioId 场景 ID
     * @param capabilityId 能力 ID
     * @return 唯一关系
     */
    default Optional<AiScenarioCapabilityRelDO> selectByUnique(Long scenarioId, Long capabilityId) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<AiScenarioCapabilityRelDO>()
                .eq(AiScenarioCapabilityRelDO::getScenarioId, scenarioId)
                .eq(AiScenarioCapabilityRelDO::getCapabilityId, capabilityId)));
    }

    /**
     * 兼容计划命名，按场景和能力查询唯一绑定关系。
     *
     * @param scenarioId 场景 ID
     * @param capabilityId 能力 ID
     * @return 唯一关系
     */
    default Optional<AiScenarioCapabilityRelDO> selectCapabilityRelByUnique(Long scenarioId, Long capabilityId) {
        return selectByUnique(scenarioId, capabilityId);
    }

    /**
     * 按场景和能力更新关系 priority。
     *
     * @param scenarioId   场景 ID
     * @param capabilityId 能力 ID
     * @param priority     新优先级
     * @return 更新行数
     */
    default int updatePriorityByUnique(Long scenarioId, Long capabilityId, Integer priority) {
        return update(new LambdaUpdateWrapper<AiScenarioCapabilityRelDO>()
                .eq(AiScenarioCapabilityRelDO::getScenarioId, scenarioId)
                .eq(AiScenarioCapabilityRelDO::getCapabilityId, capabilityId)
                .set(AiScenarioCapabilityRelDO::getPriority, priority));
    }

    /**
     * 按场景和能力删除绑定关系。
     *
     * @param scenarioId 场景 ID
     * @param capabilityId 能力 ID
     * @return 删除行数
     */
    default int deleteByUnique(Long scenarioId, Long capabilityId) {
        return delete(new LambdaQueryWrapper<AiScenarioCapabilityRelDO>()
                .eq(AiScenarioCapabilityRelDO::getScenarioId, scenarioId)
                .eq(AiScenarioCapabilityRelDO::getCapabilityId, capabilityId));
    }

    /**
     * 兼容计划命名，按场景和能力删除绑定关系。
     *
     * @param scenarioId 场景 ID
     * @param capabilityId 能力 ID
     * @return 删除行数
     */
    default int deleteCapabilityRelByUnique(Long scenarioId, Long capabilityId) {
        return deleteByUnique(scenarioId, capabilityId);
    }
}
