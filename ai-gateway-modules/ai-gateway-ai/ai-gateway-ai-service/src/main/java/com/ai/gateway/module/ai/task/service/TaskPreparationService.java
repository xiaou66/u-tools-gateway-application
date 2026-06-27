package com.ai.gateway.module.ai.task.service;

import com.ai.gateway.module.ai.task.dto.PrepareTaskCommand;
import com.ai.gateway.module.ai.task.dto.PreparedTaskContext;

/**
 * 任务上下文准备服务，为 REST 和未来 MCP tool 提供统一运行态能力编排。
 */
public interface TaskPreparationService {
    /**
     * 根据项目和场景准备任务上下文。
     *
     * @param command 准备命令
     * @return 已准备上下文
     */
    PreparedTaskContext prepare(PrepareTaskCommand command);
}
