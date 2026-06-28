package com.ai.gateway.module.ai.capability.controller.admin.vo;

import lombok.Data;

/**
 * 后台能力资源关系响应，用于恢复资源抽屉的已绑定状态。
 */
@Data
public class AdminAiCapabilityResourceRelRespVO {
    /** 资源类型。 */
    private String resourceType;
    /** 资源 ID。 */
    private Long resourceId;
    /** 同类型资源内排序值。 */
    private Integer priority;
    /** 是否为必要资源，第一版仅返回默认值。 */
    private Boolean required;
    /** 绑定级配置，第一版不在前端编辑。 */
    private String bindingConfigJson;
}
