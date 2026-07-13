package com.ai.gateway.module.system.audit.controller.admin.vo;

import com.ai.gateway.framework.common.pojo.PageParam;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/** 系统审计服务端分页组合筛选请求。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SystemAuditPageReqVO extends PageParam {
    /** 起始发生时间，包含边界。 */
    private LocalDateTime startTime;
    /** 结束发生时间，包含边界。 */
    private LocalDateTime endTime;
    /** 操作者用户 ID。 */
    private Long operatorUserId;
    /** 事件类型。 */
    private String eventType;
    /** 目标类型。 */
    private String targetType;
    /** 目标 ID。 */
    private Long targetId;
    /** 结果状态。 */
    @Pattern(regexp = "SUCCESS|FAILED", message = "结果状态必须为 SUCCESS 或 FAILED")
    private String resultStatus;
}
