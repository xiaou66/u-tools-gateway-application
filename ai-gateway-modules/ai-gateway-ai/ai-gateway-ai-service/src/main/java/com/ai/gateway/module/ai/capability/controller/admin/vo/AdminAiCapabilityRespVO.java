package com.ai.gateway.module.ai.capability.controller.admin.vo;

import lombok.Data;

import java.util.List;

/**
 * 后台能力响应对象。
 */
@Data
public class AdminAiCapabilityRespVO {
    /** 能力 ID。 */
    private Long id;
    /** 能力唯一标识。 */
    private String key;
    /** 能力名称。 */
    private String name;
    /** 能力类型。 */
    private String type;
    /** 真实对象 ID。 */
    private Long refId;
    /** 能力说明。 */
    private String description;
    /** 风险等级。 */
    private String riskLevel;
    /** 状态，1 启用，0 禁用。 */
    private Integer status;
    /** 普通标签名称集合。 */
    private List<String> tagNames;
    /** 技术栈标签名称集合。 */
    private List<String> techStackNames;
}
