package com.ai.gateway.module.ai.scenario.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 场景配置实体，用于描述一类研发任务可使用的能力集合入口。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_scenario")
public class AiScenarioDO extends BaseDO {
    /** 场景主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 场景唯一标识。 */
    private String key;
    /** 场景名称。 */
    private String name;
    /** 场景说明。 */
    private String description;
    /** 默认 Workflow Skill key。 */
    private String defaultWorkflowKey;
    /** 场景排序优先级。 */
    private Integer priority;
    /** 状态，1 启用，0 禁用。 */
    private Integer status;
}
