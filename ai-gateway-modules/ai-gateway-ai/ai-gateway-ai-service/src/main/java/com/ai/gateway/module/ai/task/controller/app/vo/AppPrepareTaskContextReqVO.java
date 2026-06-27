package com.ai.gateway.module.ai.task.controller.app.vo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * App 任务上下文准备请求，承载客户端运行态识别项目和任务场景所需的最小输入。
 */
@Data
public class AppPrepareTaskContextReqVO {
    /**
     * 项目唯一标识，用于定位项目元数据和默认场景。
     */
    @NotBlank(message = "项目标识不能为空")
    private String projectKey;

    /**
     * 用户原始任务描述，第一批暂不做语义推荐，但保留给后续匹配算法使用。
     */
    @NotBlank(message = "任务描述不能为空")
    private String task;

    /**
     * 客户端类型，用于后续区分 Codex、Claude Code 等运行态入口。
     */
    @NotBlank(message = "客户端类型不能为空")
    private String clientType;

    /**
     * 显式场景 key，传入时优先于项目默认场景。
     */
    private String explicitScenarioKey;
}
