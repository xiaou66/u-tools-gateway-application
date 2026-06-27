package com.ai.gateway.module.ai.relation.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 场景能力关系实体，用于稳定保存场景默认能力列表和排序规则。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_scenario_capability_rel")
public class AiScenarioCapabilityRelDO extends BaseDO {
    /**
     * 关系主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 场景 ID。
     */
    private Long scenarioId;

    /**
     * 能力 ID。
     */
    private Long capabilityId;

    /**
     * 排序优先级，运行态按该字段稳定返回能力。
     */
    private Integer priority;
}
