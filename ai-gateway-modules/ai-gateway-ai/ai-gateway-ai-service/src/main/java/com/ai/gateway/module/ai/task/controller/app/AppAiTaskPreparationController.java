package com.ai.gateway.module.ai.task.controller.app;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.module.ai.task.controller.app.vo.AppPrepareTaskContextReqVO;
import com.ai.gateway.module.ai.task.controller.app.vo.AppPreparedTaskContextRespVO;
import com.ai.gateway.module.ai.task.convert.AiTaskPreparationConvert;
import com.ai.gateway.module.ai.task.dto.PrepareTaskCommand;
import com.ai.gateway.module.ai.task.dto.PreparedTaskContext;
import com.ai.gateway.module.ai.task.service.TaskPreparationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * App 任务上下文接口，为 Codex、Claude Code 等客户端提供运行态配置读取入口。
 */
@RestController
@RequestMapping("/ai/task")
@RequiredArgsConstructor
public class AppAiTaskPreparationController {
    private final TaskPreparationService taskPreparationService;

    /**
     * 准备任务上下文。
     *
     * @param req 准备请求
     * @return 已准备上下文
     */
    @PostMapping("/prepare-context")
    public CommonResult<AppPreparedTaskContextRespVO> prepareContext(
            @Valid @RequestBody AppPrepareTaskContextReqVO req) {
        PrepareTaskCommand command = AiTaskPreparationConvert.INSTANCE.toCommand(req);
        PreparedTaskContext context = taskPreparationService.prepare(command);
        return CommonResult.success(AiTaskPreparationConvert.INSTANCE.toRespVO(context));
    }
}
