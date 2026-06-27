package com.ai.gateway.module.ai.capability.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 后台能力创建请求。
 */
@Data
public class AdminAiCapabilityCreateReqVO {
    /** 能力唯一标识。 */
    @NotBlank(message = "能力标识不能为空")
    @Size(max = 64, message = "能力标识不能超过 64 个字符")
    private String key;
    /** 能力名称。 */
    @NotBlank(message = "能力名称不能为空")
    @Size(max = 128, message = "能力名称不能超过 128 个字符")
    private String name;
    /** 能力类型。 */
    @NotBlank(message = "能力类型不能为空")
    private String type;
    /** 真实对象 ID。 */
    @NotNull(message = "引用 ID 不能为空")
    private Long refId;
    /** 能力说明。 */
    private String description;
    /** 风险等级。 */
    @NotBlank(message = "风险等级不能为空")
    private String riskLevel;
    /** 普通标签名称集合。 */
    private List<String> tagNames;
    /** 技术栈标签名称集合。 */
    private List<String> techStackNames;
}
