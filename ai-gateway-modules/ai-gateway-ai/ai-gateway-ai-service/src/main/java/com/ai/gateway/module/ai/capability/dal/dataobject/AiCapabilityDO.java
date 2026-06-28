package com.ai.gateway.module.ai.capability.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 能力包实体，表示场景可绑定的业务能力，不直接保存具体资源引用。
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
    /** 能力说明。 */
    private String description;
    /** 能力级风险等级，用于推荐和场景级默认策略。 */
    private String riskLevel;
    /** 状态，1 启用，0 禁用。 */
    private Integer status;
}
