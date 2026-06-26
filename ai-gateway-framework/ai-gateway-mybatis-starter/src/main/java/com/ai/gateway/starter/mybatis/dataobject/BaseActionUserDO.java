package com.ai.gateway.starter.mybatis.dataobject;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.apache.ibatis.type.JdbcType;

/**
 * 基础实体对象 - 含操作用户
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class BaseActionUserDO extends BaseDO {
    /**
     * 创建者，目前使用 SysUser 的 id 编号
     *
     */
    @TableField(fill = FieldFill.INSERT, jdbcType = JdbcType.BIGINT)
    private Long creator;

    /**
     * 更新者，目前使用 SysUser 的 id 编号
     *
     */
    @TableField(fill = FieldFill.INSERT_UPDATE, jdbcType = JdbcType.BIGINT)
    private Long updater;
}
