package com.ai.gateway.module.ai.skill.source.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Skill 执行策略，描述下发给本地 Runtime 的脚本执行授权边界。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_skill_execution_policy")
public class AiSkillExecutionPolicyDO extends BaseDO {
    /** 策略主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 授权范围类型。 */
    private String scopeType;
    /** 授权对象 ID。 */
    private Long scopeId;
    /** Runtime 类型。 */
    private String runtimeType;
    /** 是否允许脚本执行。 */
    private Boolean allowScripts;
    /** 允许执行的脚本路径。 */
    private String allowedPathsJson;
    /** 授权绑定的 commit。 */
    private String requiredCommitSha;
    /** 授权绑定的文件 hash。 */
    private String requiredHashJson;
    /** 状态，1 启用，0 禁用。 */
    private Integer status;
}
