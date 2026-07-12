package com.ai.gateway.module.system.audit.dal.dataobject;

import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 系统操作审计实体，记录身份与授权管理动作的脱敏结果和展示快照。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("system_operation_audit")
public class SystemOperationAuditDO extends BaseDO {
    /** 审计主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 便于筛选和告警的稳定事件类型。 */
    private String eventType;
    /** 操作者用户 ID，匿名失败事件允许为空。 */
    private Long operatorUserId;
    /** 操作者当时的展示名称快照。 */
    private String operatorDisplaySnapshot;
    /** 被操作对象类型。 */
    private String targetType;
    /** 被操作对象 ID。 */
    private Long targetId;
    /** 被操作对象当时的展示快照。 */
    private String targetDisplaySnapshot;
    /** 请求来源 IP。 */
    private String sourceIp;
    /** 操作结果状态。 */
    private String resultStatus;
    /** 不含密码、令牌或摘要的变更摘要。 */
    private String changeSummary;
    /** 失败原因摘要，不保存堆栈与敏感输入。 */
    private String errorSummary;
    /** 业务事件实际发生时间。 */
    private LocalDateTime occurredAt;
}
