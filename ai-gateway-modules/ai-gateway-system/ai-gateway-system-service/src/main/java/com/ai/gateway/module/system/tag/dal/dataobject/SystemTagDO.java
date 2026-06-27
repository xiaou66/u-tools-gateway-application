package com.ai.gateway.module.system.tag.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统标签实体，保存按用途去重后的标签字典。
 *
 * <p>标签字典独立于业务对象，业务对象通过映射表绑定标签，便于复用标签名称和后续统计。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("system_tag")
public class SystemTagDO extends BaseDO {
    /**
     * 标签主键。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 标签名称，同一用途下唯一。
     */
    private String name;

    /**
     * 标签用途，例如 GENERAL、TECH_STACK。
     */
    private String purpose;
}
