/*
 * 业务定位：声明自有 MCP Token 创建页的配置查询边界，与 Token 生命周期写模型保持分离。
 */
package com.ai.gateway.module.ai.mcp.token.service;

import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppMcpTokenCreateProjectOptionRespVO;

import java.util.List;

/**
 * MCP Token 创建选项查询服务，仅返回用户创建 Token 所需的安全投影。
 */
public interface AiMcpTokenCreateOptionsQueryService {
    /**
     * 查询启用项目及各项目已绑定的启用场景，并按名称稳定排序。
     *
     * @return 安全的创建选项列表
     */
    List<AppMcpTokenCreateProjectOptionRespVO> listOptions();
}
