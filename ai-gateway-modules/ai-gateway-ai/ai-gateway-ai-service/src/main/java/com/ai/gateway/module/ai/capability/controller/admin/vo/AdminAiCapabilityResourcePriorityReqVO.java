package com.ai.gateway.module.ai.capability.controller.admin.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 后台能力资源排序请求，第一版只用于 Skill 下发顺序。
 */
@Data
public class AdminAiCapabilityResourcePriorityReqVO {
    /** 能力 ID。 */
    @NotNull(message = "能力 ID 不能为空")
    private Long capabilityId;
    /** 资源类型，第一版必须为 SKILL。 */
    @NotBlank(message = "资源类型不能为空")
    private String resourceType;
    /** 排序条目。 */
    @Valid
    @NotEmpty(message = "排序条目不能为空")
    private List<ResourcePriorityItem> items;

    /**
     * 单个资源排序条目。
     */
    @Data
    public static class ResourcePriorityItem {
        /** 资源 ID。 */
        @NotNull(message = "资源 ID 不能为空")
        private Long resourceId;
        /** 同类型资源内排序值。 */
        @NotNull(message = "排序值不能为空")
        private Integer priority;
    }
}
