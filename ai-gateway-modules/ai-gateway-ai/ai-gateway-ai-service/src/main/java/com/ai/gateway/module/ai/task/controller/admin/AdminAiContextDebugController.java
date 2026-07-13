/*
 * 业务定位：为控制台提供受 RBAC 保护的上下文准备入口，与 App Runtime 身份边界保持分离。
 */
package com.ai.gateway.module.ai.task.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.module.ai.task.controller.app.vo.AppPrepareTaskContextReqVO;
import com.ai.gateway.module.ai.task.controller.app.vo.AppPreparedTaskContextRespVO;
import com.ai.gateway.module.ai.task.convert.AiTaskPreparationConvert;
import com.ai.gateway.module.ai.task.dto.PreparedTaskContext;
import com.ai.gateway.module.ai.task.service.TaskPreparationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 控制台上下文调试 Controller，复用运行时准备服务但使用独立授权入口。 */
@RestController
@RequestMapping("/ai/context-debug")
@RequiredArgsConstructor
public class AdminAiContextDebugController {
    /** 统一任务上下文准备服务。 */
    private final TaskPreparationService taskPreparationService;

    /** 执行受保护的上下文准备。 */
    @PostMapping("/prepare")
    @SaCheckPermission(AI_CONTEXT_PREPARE)
    public CommonResult<AppPreparedTaskContextRespVO> prepare(
            @Valid @RequestBody AppPrepareTaskContextReqVO req) {
        PreparedTaskContext context = taskPreparationService.prepare(
                AiTaskPreparationConvert.INSTANCE.toCommand(req));
        return CommonResult.success(AiTaskPreparationConvert.INSTANCE.toRespVO(context));
    }
}
