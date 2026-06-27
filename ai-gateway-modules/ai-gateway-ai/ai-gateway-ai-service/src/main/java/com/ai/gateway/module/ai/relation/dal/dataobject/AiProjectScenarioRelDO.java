package com.ai.gateway.module.ai.relation.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 项目场景关系实体，用于表达某个项目显式启用的场景范围。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_project_scenario_rel")
public class AiProjectScenarioRelDO extends BaseDO {
    /**
     * 关系主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 项目 ID。
     */
    private Long projectId;

    /**
     * 场景 ID。
     */
    private Long scenarioId;
}
