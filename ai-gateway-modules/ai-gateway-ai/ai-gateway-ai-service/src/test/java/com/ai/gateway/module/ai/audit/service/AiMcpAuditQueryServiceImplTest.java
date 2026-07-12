package com.ai.gateway.module.ai.audit.service;

import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditPageReqVO;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditRespVO;
import com.ai.gateway.module.ai.audit.dal.mapper.AiMcpAuditLogMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * MCP 审计查询服务测试，固定分页、删除 Token 展示与查询边界。
 */
@ExtendWith(MockitoExtension.class)
class AiMcpAuditQueryServiceImplTest {

    @Mock
    private AiMcpAuditLogMapper auditLogMapper;

    @InjectMocks
    private AiMcpAuditQueryServiceImpl queryService;

    /**
     * Token 被删除后审计记录仍需保留可识别关联，但不得构造任何凭证字段。
     */
    @Test
    void page_shouldPreserveDeletedTokenAuditWithoutSecrets() {
        AdminAiMcpAuditRespVO row = auditRow(9L, 42L, null);
        Page<AdminAiMcpAuditRespVO> page = new Page<>(1, 20);
        page.setRecords(List.of(row));
        page.setTotal(1);
        when(auditLogMapper.selectAuditPage(any(), any())).thenReturn(page);

        PageResult<AdminAiMcpAuditRespVO> result = queryService.page(new AdminAiMcpAuditPageReqVO());

        assertEquals("已删除 Token #42", result.getList().getFirst().getTokenDisplayName());
        assertFalse(result.getList().getFirst().toString().contains("uai_mcp_"));
        assertFalse(result.getList().getFirst().toString().contains("tokenHash"));
    }

    /**
     * 起止时间倒置必须在访问数据库前失败，避免返回误导性的空列表。
     */
    @Test
    void page_shouldRejectReversedTimeRange() {
        AdminAiMcpAuditPageReqVO req = new AdminAiMcpAuditPageReqVO();
        req.setStartTime(LocalDateTime.of(2026, 7, 12, 12, 0));
        req.setEndTime(LocalDateTime.of(2026, 7, 12, 11, 0));

        ServiceException error = assertThrows(ServiceException.class, () -> queryService.page(req));

        assertEquals("开始时间不能晚于结束时间", error.getMessage());
    }

    /**
     * 详情不存在时返回明确业务错误，页面无需把空响应解释为网络异常。
     */
    @Test
    void get_shouldRejectMissingAudit() {
        when(auditLogMapper.selectAuditById(404L)).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class, () -> queryService.get(404L));

        assertEquals("审计记录不存在", error.getMessage());
    }

    /**
     * 创建测试响应，只填充查询服务需要补充的 Token 展示字段。
     */
    private AdminAiMcpAuditRespVO auditRow(Long id, Long tokenId, String tokenDisplayName) {
        AdminAiMcpAuditRespVO row = new AdminAiMcpAuditRespVO();
        row.setId(id);
        row.setTokenId(tokenId);
        row.setTokenDisplayName(tokenDisplayName);
        return row;
    }
}
