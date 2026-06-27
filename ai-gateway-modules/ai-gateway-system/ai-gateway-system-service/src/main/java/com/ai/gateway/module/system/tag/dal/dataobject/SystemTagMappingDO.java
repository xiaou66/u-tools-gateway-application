package com.ai.gateway.module.system.tag.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统标签映射实体，保存标签与业务资源之间的绑定关系。
 *
 * <p>映射表冗余 purpose 是为了支持字段级整体替换，例如只替换技术栈标签而不影响普通标签。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("system_tag_mapping")
public class SystemTagMappingDO extends BaseDO {
    /**
     * 映射主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 被打标签的业务模块，例如 PROJECT、SCENARIO。
     */
    private String module;

    /**
     * 标签用途，用于字段级替换和查询。
     */
    private String purpose;

    /**
     * 被打标签资源 ID。
     */
    private Long refId;

    /**
     * 标签 ID。
     */
    private Long tagId;

    /**
     * 更新批次 key，用于整体替换时区分新旧映射。
     */
    private String updateKey;
}
