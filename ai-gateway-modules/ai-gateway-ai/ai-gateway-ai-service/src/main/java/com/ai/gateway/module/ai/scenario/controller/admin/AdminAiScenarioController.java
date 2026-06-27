package com.ai.gateway.module.ai.scenario.controller.admin;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioCreateReqVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioPageReqVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioRespVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioUpdateReqVO;
import com.ai.gateway.module.ai.scenario.service.AiScenarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 后台 AI 场景接口。
 */
@RestController
@RequestMapping("/ai/scenarios")
@RequiredArgsConstructor
public class AdminAiScenarioController {
    private final AiScenarioService scenarioService;

    /** 分页查询场景。 */
    @GetMapping("/page")
    public CommonResult<PageResult<AdminAiScenarioRespVO>> page(@Valid AdminAiScenarioPageReqVO req) {
        return CommonResult.success(scenarioService.pageScenarios(req));
    }

    /** 获取场景详情。 */
    @GetMapping("/get")
    public CommonResult<AdminAiScenarioRespVO> get(@RequestParam("id") Long id) {
        return CommonResult.success(scenarioService.getScenario(id));
    }

    /** 创建场景。 */
    @PostMapping("/create")
    public CommonResult<Long> create(@Valid @RequestBody AdminAiScenarioCreateReqVO req) {
        return CommonResult.success(scenarioService.createScenario(req));
    }

    /** 更新场景。 */
    @PutMapping("/update")
    public CommonResult<Boolean> update(@Valid @RequestBody AdminAiScenarioUpdateReqVO req) {
        scenarioService.updateScenario(req);
        return CommonResult.success(true);
    }

    /** 更新场景状态。 */
    @PutMapping("/update-status")
    public CommonResult<Boolean> updateStatus(@Valid @RequestBody AdminAiUpdateStatusReqVO req) {
        scenarioService.updateScenarioStatus(req);
        return CommonResult.success(true);
    }
}
