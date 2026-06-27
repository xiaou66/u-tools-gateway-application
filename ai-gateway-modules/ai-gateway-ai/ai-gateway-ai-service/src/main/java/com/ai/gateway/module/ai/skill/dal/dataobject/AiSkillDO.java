package com.ai.gateway.module.ai.skill.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI Skill 配置实体，保存可返回给客户端的提示词、SOP、Workflow 或知识内容。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_skill")
public class AiSkillDO extends BaseDO {
    /** Skill 主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** Skill 唯一标识。 */
    private String key;
    /** Skill 名称。 */
    private String name;
    /** Skill 类型。 */
    private String type;
    /** Skill 版本号。 */
    private String version;
    /** Skill 内容。 */
    private String content;
    /** 内容格式。 */
    private String contentFormat;
    /** 状态，1 启用，0 禁用。 */
    private Integer status;
}
