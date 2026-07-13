package com.ai.gateway.module.system.user.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * 系统用户实体，保存控制台人员身份、密码摘要和授权并发版本。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("\"system_user\"")
public class SystemUserDO extends BaseDO {
    /** 用户主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 创建后不可修改的用户名。 */
    private String username;
    /** 用于忽略大小写唯一性与查询的规范化用户名。 */
    private String normalizedUsername;
    /** 操作界面和审计中展示的名称。 */
    private String displayName;
    /** Argon2id 密码摘要，永不保存明文。 */
    @ToString.Exclude
    private String passwordHash;
    /** 用户是否允许登录和继续访问。 */
    private Boolean enabled;
    /** 是否只允许进入首次改密流程。 */
    private Boolean forcePasswordChange;
    /** 最近一次成功登录时间。 */
    private LocalDateTime lastLoginTime;
    /** 最近一次成功登录来源 IP。 */
    private String lastLoginIp;
    /** 用户角色变更的乐观锁版本。 */
    private Integer authorizationVersion;
    /** 创建该用户的操作者 ID，引导账号允许为空。 */
    private Long creatorId;
    /** 最近更新该用户的操作者 ID，引导账号允许为空。 */
    private Long updaterId;
}
