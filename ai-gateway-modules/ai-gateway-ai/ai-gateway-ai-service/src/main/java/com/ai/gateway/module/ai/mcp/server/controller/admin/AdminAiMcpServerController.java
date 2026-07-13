package com.ai.gateway.module.ai.mcp.server.controller.admin;

import static com.ai.gateway.module.system.api.permission.SystemPermissionCodes.*;

import cn.dev33.satoken.annotation.SaCheckPermission;

import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpServerCreateReqVO;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpServerDeleteImpactRespVO;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpServerRespVO;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpServerUpdateReqVO;
import com.ai.gateway.module.ai.mcp.server.controller.admin.vo.AdminAiMcpToolRespVO;
import com.ai.gateway.module.ai.mcp.server.service.AiMcpServerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台外部 MCP Server 接口，供管理员维护聚合代理的外部工具来源。
 */
@RestController
@RequestMapping("/ai/mcp-servers")
@RequiredArgsConstructor
public class AdminAiMcpServerController {
    private final AiMcpServerService serverService;

    /** 分页查询外部 MCP Server。 */
    @GetMapping("/page")
    @SaCheckPermission(AI_MCP_SERVER_READ)
    public CommonResult<PageResult<AdminAiMcpServerRespVO>> page(
            @RequestParam(value = "pageNo", defaultValue = "1") Long pageNo,
            @RequestParam(value = "pageSize", defaultValue = "10") Long pageSize) {
        return CommonResult.success(serverService.pageServers(pageNo, pageSize));
    }

    /** 获取外部 MCP Server 详情。 */
    @GetMapping("/get")
    @SaCheckPermission(AI_MCP_SERVER_READ)
    public CommonResult<AdminAiMcpServerRespVO> get(@RequestParam("id") Long id) {
        return CommonResult.success(serverService.getServer(id));
    }

    /** 创建外部 MCP Server。 */
    @PostMapping("/create")
    @SaCheckPermission(AI_MCP_SERVER_CREATE)
    public CommonResult<Long> create(@Valid @RequestBody AdminAiMcpServerCreateReqVO req) {
        return CommonResult.success(serverService.createServer(req));
    }

    /** 更新外部 MCP Server。 */
    @PutMapping("/update")
    @SaCheckPermission(AI_MCP_SERVER_UPDATE)
    public CommonResult<Boolean> update(@Valid @RequestBody AdminAiMcpServerUpdateReqVO req) {
        serverService.updateServer(req);
        return CommonResult.success(true);
    }

    /** 更新外部 MCP Server 状态。 */
    @PutMapping("/update-status")
    @SaCheckPermission(AI_MCP_SERVER_UPDATE_STATUS)
    public CommonResult<Boolean> updateStatus(@Valid @RequestBody AdminAiUpdateStatusReqVO req) {
        serverService.updateServerStatus(req);
        return CommonResult.success(true);
    }

    /** 手动同步外部 MCP tools/list。 */
    @PostMapping("/sync-tools")
    @SaCheckPermission(AI_MCP_SERVER_SYNC)
    public CommonResult<Boolean> syncTools(@RequestParam("serverId") Long serverId) {
        serverService.syncTools(serverId);
        return CommonResult.success(true);
    }

    /** 查询 Server 下的工具快照。 */
    @GetMapping("/tools")
    @SaCheckPermission(AI_MCP_SERVER_READ)
    public CommonResult<List<AdminAiMcpToolRespVO>> listTools(@RequestParam("serverId") Long serverId) {
        return CommonResult.success(serverService.listTools(serverId));
    }

    /** 查询 Server 物理删除的影响范围。 */
    @GetMapping("/delete-impact")
    @SaCheckPermission(AI_MCP_SERVER_READ)
    public CommonResult<AdminAiMcpServerDeleteImpactRespVO> deleteImpact(@RequestParam("id") Long id) {
        return CommonResult.success(serverService.getDeleteImpact(id));
    }

    /** 确认后物理删除 Server 及其运行配置关系，审计历史不删除。 */
    @DeleteMapping("/delete")
    @SaCheckPermission(AI_MCP_SERVER_DELETE)
    public CommonResult<Boolean> delete(@RequestParam("id") Long id) {
        serverService.deleteServer(id);
        return CommonResult.success(true);
    }
}
