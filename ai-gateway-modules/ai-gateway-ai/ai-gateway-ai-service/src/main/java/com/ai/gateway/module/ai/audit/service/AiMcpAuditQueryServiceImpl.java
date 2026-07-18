package com.ai.gateway.module.ai.audit.service;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditFilterOptionRespVO;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditFilterOptionsReqVO;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditPageReqVO;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditRespVO;
import com.ai.gateway.module.ai.audit.dal.mapper.AiMcpAuditLogMapper;
import com.ai.gateway.module.ai.mcp.common.AiMcpConstants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Set;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * MCP 审计查询实现，集中校验管理筛选条件并补充已删除 Token 的稳定展示语义。
 */
@Service
@RequiredArgsConstructor
public class AiMcpAuditQueryServiceImpl implements AiMcpAuditQueryService {

    /** 候选接口允许的最大页大小，避免关键词为空时返回过大的响应。 */
    private static final int MAX_FILTER_OPTION_PAGE_SIZE = 50;

    private static final Set<String> RESULT_STATUSES = Set.of(
            AiMcpAuditService.STATUS_SUCCESS,
            AiMcpAuditService.STATUS_FAILED,
            AiMcpAuditService.STATUS_UNKNOWN);
    private static final Set<String> TOOL_SOURCES = Set.of(
            AiMcpConstants.TOOL_SOURCE_BUILTIN,
            AiMcpConstants.TOOL_SOURCE_EXTERNAL_MCP);

    private final AiMcpAuditLogMapper auditLogMapper;

    /**
     * 查询分页并补全只用于展示的 Token 名称。
     */
    @Override
    public PageResult<AdminAiMcpAuditRespVO> page(AdminAiMcpAuditPageReqVO req) {
        validate(req);
        Page<AdminAiMcpAuditRespVO> page = auditLogMapper.selectAuditPage(
                new Page<>(req.getPageNo(), req.getPageSize()), req);
        page.getRecords().forEach(this::fillTokenDisplayName);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    /**
     * 只从审计历史读取候选，避免当前资源列表遗漏已改名或已删除的历史值。
     */
    @Override
    public PageResult<AdminAiMcpAuditFilterOptionRespVO> filterOptions(
            AdminAiMcpAuditFilterOptionsReqVO req) {
        validateFilterOptions(req);
        Page<AdminAiMcpAuditFilterOptionRespVO> page = new Page<>(req.getPageNo(), req.getPageSize());
        Page<AdminAiMcpAuditFilterOptionRespVO> result = switch (req.getField()) {
            case "project" -> auditLogMapper.selectProjectFilterOptions(page, req);
            case "scenario" -> auditLogMapper.selectScenarioFilterOptions(page, req);
            case "token" -> auditLogMapper.selectTokenFilterOptions(page, req);
            case "server" -> auditLogMapper.selectServerFilterOptions(page, req);
            case "tool" -> auditLogMapper.selectToolFilterOptions(page, req);
            default -> throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "审计筛选字段不合法");
        };
        return new PageResult<>(result.getRecords(), result.getTotal());
    }

    /**
     * 查询详情并保持删除 Token 后的历史可读性。
     */
    @Override
    public AdminAiMcpAuditRespVO get(Long id) {
        AdminAiMcpAuditRespVO audit = auditLogMapper.selectAuditById(id);
        if (audit == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "审计记录不存在");
        }
        fillTokenDisplayName(audit);
        return audit;
    }

    /** 校验组合筛选的时间边界和枚举值。 */
    private void validate(AdminAiMcpAuditPageReqVO req) {
        if (req.getStartTime() != null && req.getEndTime() != null
                && req.getStartTime().isAfter(req.getEndTime())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "开始时间不能晚于结束时间");
        }
        validateOption(req.getResultStatus(), RESULT_STATUSES, "调用结果状态不合法");
        validateOption(req.getToolSource(), TOOL_SOURCES, "工具来源不合法");
    }

    /** 校验候选请求边界，避免非法字段和超大分页进入动态查询分支。 */
    private void validateFilterOptions(AdminAiMcpAuditFilterOptionsReqVO req) {
        if (!StringUtils.hasText(req.getField())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "审计筛选字段不能为空");
        }
        if (req.getPageSize() > MAX_FILTER_OPTION_PAGE_SIZE) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "审计筛选候选分页过大");
        }
        validateOption(req.getToolSource(), TOOL_SOURCES, "工具来源不合法");
    }

    /** 校验可选字符串是否属于允许集合。 */
    private void validateOption(String value, Set<String> options, String message) {
        if (StringUtils.hasText(value) && !options.contains(value)) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, message);
        }
    }

    /** 为未关联或已删除 Token 的历史记录生成安全展示名。 */
    private void fillTokenDisplayName(AdminAiMcpAuditRespVO audit) {
        if (audit.getTokenId() == null) {
            audit.setTokenDisplayName("未关联 Token");
            return;
        }
        if (!StringUtils.hasText(audit.getTokenDisplayName())) {
            audit.setTokenDisplayName("已删除 Token #" + audit.getTokenId());
        }
    }
}
