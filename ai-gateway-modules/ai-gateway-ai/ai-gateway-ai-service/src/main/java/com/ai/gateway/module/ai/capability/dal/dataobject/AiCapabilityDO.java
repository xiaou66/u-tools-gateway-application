package com.ai.gateway.module.ai.capability.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 能力索引实体，统一承载 Skill、Workflow Skill 和预留 Tool 的推荐与风险信息。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_capability")
public class AiCapabilityDO extends BaseDO {
    /** 能力主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 能力唯一标识。 */
    private String key;
    /** 能力名称。 */
    private String name;
    /** 能力类型。 */
    private String type;
    /** 真实对象 ID。 */
    private Long refId;
    /** 能力说明。 */
    private String description;
    /** 风险等级。 */
    private String riskLevel;
    /** 状态，1 启用，0 禁用。 */
    private Integer status;
}
