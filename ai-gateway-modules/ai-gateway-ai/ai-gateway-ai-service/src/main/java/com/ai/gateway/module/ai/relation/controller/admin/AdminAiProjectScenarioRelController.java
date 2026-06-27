package com.ai.gateway.module.ai.relation.controller.admin;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioBindReqVO;
import com.ai.gateway.module.ai.relation.service.AiConfigRelationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台项目场景关系接口，用于配置项目可用场景范围。
 */
@RestController
@RequestMapping("/ai/projects/scenarios")
@RequiredArgsConstructor
public class AdminAiProjectScenarioRelController {
    private final AiConfigRelationService relationService;

    /**
     * 绑定项目和场景。
     *
     * @param req 绑定请求
     * @return 是否成功
     */
    @PostMapping("/bind")
    public CommonResult<Boolean> bind(@Valid @RequestBody AdminAiProjectScenarioBindReqVO req) {
        relationService.bindProjectScenario(req);
        return CommonResult.success(true);
    }

    /**
     * 解绑项目和场景。
     *
     * @param projectId 项目 ID
     * @param scenarioId 场景 ID
     * @return 是否成功
     */
    @DeleteMapping("/unbind")
    public CommonResult<Boolean> unbind(@RequestParam("projectId") Long projectId,
                                        @RequestParam("scenarioId") Long scenarioId) {
        relationService.unbindProjectScenario(projectId, scenarioId);
        return CommonResult.success(true);
    }
}
