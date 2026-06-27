package com.ai.gateway.module.ai.capability.service;

import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityCreateReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityPageReqVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityRespVO;
import com.ai.gateway.module.ai.capability.controller.admin.vo.AdminAiCapabilityUpdateReqVO;
import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityDO;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * AI 能力服务。
 */
public interface AiCapabilityService extends IService<AiCapabilityDO> {
    /** 创建能力。 */
    Long createCapability(AdminAiCapabilityCreateReqVO req);
    /** 更新能力。 */
    void updateCapability(AdminAiCapabilityUpdateReqVO req);
    /** 更新能力状态。 */
    void updateCapabilityStatus(AdminAiUpdateStatusReqVO req);
    /** 获取能力详情。 */
    AdminAiCapabilityRespVO getCapability(Long id);
    /** 分页查询能力。 */
    PageResult<AdminAiCapabilityRespVO> pageCapabilities(AdminAiCapabilityPageReqVO req);
}
