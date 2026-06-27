package com.ai.gateway.module.ai.project.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 项目配置实体，只保存项目元数据，不保存源码、Git 地址或本地路径。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_project")
public class AiProjectDO extends BaseDO {
    /**
     * 项目主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 项目唯一标识。
     */
    private String key;

    /**
     * 项目名称。
     */
    private String name;

    /**
     * 展示名称，用于后台和上下文响应展示。
     */
    private String displayName;

    /**
     * 项目说明。
     */
    private String description;

    /**
     * 默认场景 key，prepare-context 未显式传场景时使用。
     */
    private String defaultScenarioKey;

    /**
     * 状态，1 启用，0 禁用。
     */
    private Integer status;
}
