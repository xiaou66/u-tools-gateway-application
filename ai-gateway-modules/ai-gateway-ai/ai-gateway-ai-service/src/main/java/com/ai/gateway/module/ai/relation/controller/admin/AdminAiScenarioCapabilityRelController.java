package com.ai.gateway.module.ai.relation.controller.admin;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilityBindReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilityRelRespVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiScenarioCapabilitySyncReqVO;
import com.ai.gateway.module.ai.relation.service.AiConfigRelationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台场景能力关系接口，用于维护场景默认推荐能力列表。
 */
@RestController
@RequestMapping("/ai/scenarios/capabilities")
@RequiredArgsConstructor
public class AdminAiScenarioCapabilityRelController {
    private final AiConfigRelationService relationService;

    /**
     * 查询场景已绑定的能力关系。
     *
     * @param scenarioId 场景 ID
     * @return 已绑定能力关系
     */
    @GetMapping("/list")
    public CommonResult<List<AdminAiScenarioCapabilityRelRespVO>> list(@RequestParam("scenarioId") Long scenarioId) {
        return CommonResult.success(relationService.listScenarioCapabilityRels(scenarioId));
    }

    /**
     * 按差异保存场景能力关系。
     *
     * @param req 差异保存请求
     * @return 是否成功
     */
    @PutMapping("/sync")
    public CommonResult<Boolean> sync(@Valid @RequestBody AdminAiScenarioCapabilitySyncReqVO req) {
        relationService.syncScenarioCapabilities(req);
        return CommonResult.success(true);
    }

    /**
     * 绑定场景和能力。
     *
     * @param req 绑定请求
     * @return 是否成功
     */
    @PostMapping("/bind")
    public CommonResult<Boolean> bind(@Valid @RequestBody AdminAiScenarioCapabilityBindReqVO req) {
        relationService.bindScenarioCapability(req);
        return CommonResult.success(true);
    }

    /**
     * 解绑场景和能力。
     *
     * @param scenarioId 场景 ID
     * @param capabilityId 能力 ID
     * @return 是否成功
     */
    @DeleteMapping("/unbind")
    public CommonResult<Boolean> unbind(@RequestParam("scenarioId") Long scenarioId,
                                        @RequestParam("capabilityId") Long capabilityId) {
        relationService.unbindScenarioCapability(scenarioId, capabilityId);
        return CommonResult.success(true);
    }
}
