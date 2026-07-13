package com.ai.gateway.module.ai.relation.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioBindReqVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioRelRespVO;
import com.ai.gateway.module.ai.relation.controller.admin.vo.AdminAiProjectScenarioSyncReqVO;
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
 * 后台项目场景关系接口，用于配置项目可用场景范围。
 */
@RestController
@RequestMapping("/ai/projects/scenarios")
@RequiredArgsConstructor
public class AdminAiProjectScenarioRelController {
    private final AiConfigRelationService relationService;

    /**
     * 查询项目已绑定的场景关系。
     *
     * @param projectId 项目 ID
     * @return 已绑定场景关系
     */
    @GetMapping("/list")
    @SaCheckPermission(AI_PROJECT_READ)
    public CommonResult<List<AdminAiProjectScenarioRelRespVO>> list(@RequestParam("projectId") Long projectId) {
        return CommonResult.success(relationService.listProjectScenarioRels(projectId));
    }

    /**
     * 按差异保存项目场景关系。
     *
     * @param req 差异保存请求
     * @return 是否成功
     */
    @PutMapping("/sync")
    @SaCheckPermission(AI_PROJECT_ASSIGN_SCENARIO)
    public CommonResult<Boolean> sync(@Valid @RequestBody AdminAiProjectScenarioSyncReqVO req) {
        relationService.syncProjectScenarios(req);
        return CommonResult.success(true);
    }

    /**
     * 绑定项目和场景。
     *
     * @param req 绑定请求
     * @return 是否成功
     */
    @PostMapping("/bind")
    @SaCheckPermission(AI_PROJECT_ASSIGN_SCENARIO)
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
    @SaCheckPermission(AI_PROJECT_ASSIGN_SCENARIO)
    public CommonResult<Boolean> unbind(@RequestParam("projectId") Long projectId,
                                        @RequestParam("scenarioId") Long scenarioId) {
        relationService.unbindProjectScenario(projectId, scenarioId);
        return CommonResult.success(true);
    }
}
