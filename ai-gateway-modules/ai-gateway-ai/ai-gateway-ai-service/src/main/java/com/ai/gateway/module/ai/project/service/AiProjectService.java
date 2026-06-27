package com.ai.gateway.module.ai.project.service;

import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectCreateReqVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectPageReqVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectRespVO;
import com.ai.gateway.module.ai.project.controller.admin.vo.AdminAiProjectUpdateReqVO;
import com.ai.gateway.module.ai.project.dal.dataobject.AiProjectDO;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * AI 项目服务，负责项目元数据生命周期和标签联动。
 */
public interface AiProjectService extends IService<AiProjectDO> {
    /**
     * 创建项目。
     *
     * @param req 创建请求
     * @return 项目 ID
     */
    Long createProject(AdminAiProjectCreateReqVO req);

    /**
     * 更新项目。
     *
     * @param req 更新请求
     */
    void updateProject(AdminAiProjectUpdateReqVO req);

    /**
     * 更新项目状态。
     *
     * @param req 状态更新请求
     */
    void updateProjectStatus(AdminAiUpdateStatusReqVO req);

    /**
     * 获取项目详情。
     *
     * @param id 项目 ID
     * @return 项目详情
     */
    AdminAiProjectRespVO getProject(Long id);

    /**
     * 分页查询项目。
     *
     * @param req 分页请求
     * @return 项目分页结果
     */
    PageResult<AdminAiProjectRespVO> pageProjects(AdminAiProjectPageReqVO req);
}
