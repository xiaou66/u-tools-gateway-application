package com.ai.gateway.module.ai.task.dto;

import lombok.Data;

/**
 * 任务上下文准备命令，隔离 App 请求模型和服务内部处理模型。
 */
@Data
public class PrepareTaskCommand {
    /**
     * 项目唯一标识。
     */
    private String projectKey;

    /**
     * 用户任务描述。
     */
    private String task;

    /**
     * 客户端类型。
     */
    private String clientType;

    /**
     * 显式场景 key。
     */
    private String explicitScenarioKey;
}
