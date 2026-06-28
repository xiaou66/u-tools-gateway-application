package com.ai.gateway.module.ai.relation.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 场景能力差异保存请求，承载新增、移除和 priority 更新三类变化。
 */
@Data
public class AdminAiScenarioCapabilitySyncReqVO {
    /**
     * 场景 ID，是能力关系编辑的来源对象。
     */
    @NotNull(message = "场景 ID 不能为空")
    private Long scenarioId;

    /**
     * 本次保存需要新增绑定的能力列表。
     */
    private List<CapabilityPriorityItem> addCapabilities;

    /**
     * 本次保存需要移除绑定的能力 ID 列表。
     */
    private List<Long> removeCapabilityIds;

    /**
     * 本次保存需要调整 priority 的能力列表。
     */
    private List<CapabilityPriorityItem> updatePriorities;

    /**
     * 能力与 priority 条目。
     */
    @Data
    public static class CapabilityPriorityItem {
        /**
         * 能力 ID。
         */
        @NotNull(message = "能力 ID 不能为空")
        private Long capabilityId;

        /**
         * 场景内能力排序优先级，为空时由服务层使用默认值。
         */
        private Integer priority;
    }
}
