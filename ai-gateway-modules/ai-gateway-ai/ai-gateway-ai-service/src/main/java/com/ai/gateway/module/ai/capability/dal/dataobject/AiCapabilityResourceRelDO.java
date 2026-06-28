package com.ai.gateway.module.ai.capability.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 能力资源关系实体，保存能力包与 Skill、HTTP Tool、MCP 资源的绑定关系。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_capability_resource_rel")
public class AiCapabilityResourceRelDO extends BaseDO {
    /** 关系主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 能力 ID，是资源组合所属的业务能力包。 */
    private Long capabilityId;
    /** 资源类型，决定 resourceId 指向的资源表。 */
    private String resourceType;
    /** 资源 ID，按 resourceType 指向具体资源。 */
    private Long resourceId;
    /** 同一能力和资源类型内的顺序，第一阶段仅用于 Skill 下发顺序。 */
    private Integer priority;
    /** 是否为必要资源，第一版预留且默认不影响运行时判断。 */
    private Boolean required;
    /** 绑定级配置，不保存密钥，仅用于后续资源在当前能力内的使用参数。 */
    private String bindingConfigJson;
}
