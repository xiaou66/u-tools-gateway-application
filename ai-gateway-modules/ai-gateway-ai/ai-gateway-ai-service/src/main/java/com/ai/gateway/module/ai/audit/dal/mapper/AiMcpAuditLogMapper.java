package com.ai.gateway.module.ai.audit.dal.mapper;

import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditPageReqVO;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditFilterOptionRespVO;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditFilterOptionsReqVO;
import com.ai.gateway.module.ai.audit.controller.admin.vo.AdminAiMcpAuditRespVO;
import com.ai.gateway.module.ai.audit.dal.dataobject.AiMcpAuditLogDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * MCP 审计日志 Mapper。
 *
 * <p>写入继续使用 MyBatis-Plus，后台组合筛选和 Token 展示使用 XML 读模型，
 * 避免把管理查询字段耦合进持久化实体。</p>
 */
@Mapper
public interface AiMcpAuditLogMapper extends BaseMapper<AiMcpAuditLogDO> {

    /**
     * 按管理端条件分页查询安全审计摘要。
     *
     * @param page 分页参数
     * @param req 查询条件
     * @return 审计摘要分页
     */
    Page<AdminAiMcpAuditRespVO> selectAuditPage(
            Page<AdminAiMcpAuditRespVO> page,
            @Param("req") AdminAiMcpAuditPageReqVO req);

    /**
     * 查询单条安全审计摘要。
     *
     * @param id 审计主键
     * @return 审计摘要，不存在时返回 null
     */
    AdminAiMcpAuditRespVO selectAuditById(@Param("id") Long id);

    /** 查询 Project 历史筛选候选。 */
    Page<AdminAiMcpAuditFilterOptionRespVO> selectProjectFilterOptions(
            Page<AdminAiMcpAuditFilterOptionRespVO> page,
            @Param("req") AdminAiMcpAuditFilterOptionsReqVO req);

    /** 查询 Scenario 历史筛选候选。 */
    Page<AdminAiMcpAuditFilterOptionRespVO> selectScenarioFilterOptions(
            Page<AdminAiMcpAuditFilterOptionRespVO> page,
            @Param("req") AdminAiMcpAuditFilterOptionsReqVO req);

    /** 查询 Token 历史筛选候选。 */
    Page<AdminAiMcpAuditFilterOptionRespVO> selectTokenFilterOptions(
            Page<AdminAiMcpAuditFilterOptionRespVO> page,
            @Param("req") AdminAiMcpAuditFilterOptionsReqVO req);

    /** 查询 MCP Server 历史筛选候选。 */
    Page<AdminAiMcpAuditFilterOptionRespVO> selectServerFilterOptions(
            Page<AdminAiMcpAuditFilterOptionRespVO> page,
            @Param("req") AdminAiMcpAuditFilterOptionsReqVO req);

    /** 查询工具历史筛选候选。 */
    Page<AdminAiMcpAuditFilterOptionRespVO> selectToolFilterOptions(
            Page<AdminAiMcpAuditFilterOptionRespVO> page,
            @Param("req") AdminAiMcpAuditFilterOptionsReqVO req);
}
