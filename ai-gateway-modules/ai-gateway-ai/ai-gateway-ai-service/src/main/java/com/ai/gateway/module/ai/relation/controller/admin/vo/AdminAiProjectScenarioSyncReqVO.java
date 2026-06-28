package com.ai.gateway.module.ai.relation.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 项目场景差异保存请求，表示一次抽屉保存产生的新增和移除关系。
 */
@Data
public class AdminAiProjectScenarioSyncReqVO {
    /**
     * 项目 ID，是关系编辑的来源对象。
     */
    @NotNull(message = "项目 ID 不能为空")
    private Long projectId;

    /**
     * 本次保存需要新增绑定的场景 ID 列表。
     */
    private List<Long> addScenarioIds;

    /**
     * 本次保存需要移除绑定的场景 ID 列表。
     */
    private List<Long> removeScenarioIds;
}
