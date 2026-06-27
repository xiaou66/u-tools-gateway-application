package com.ai.gateway.module.ai.scenario.service;

import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.common.vo.AdminAiUpdateStatusReqVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioCreateReqVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioPageReqVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioRespVO;
import com.ai.gateway.module.ai.scenario.controller.admin.vo.AdminAiScenarioUpdateReqVO;
import com.ai.gateway.module.ai.scenario.dal.dataobject.AiScenarioDO;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * AI 场景服务。
 */
public interface AiScenarioService extends IService<AiScenarioDO> {
    /** 创建场景。 */
    Long createScenario(AdminAiScenarioCreateReqVO req);
    /** 更新场景。 */
    void updateScenario(AdminAiScenarioUpdateReqVO req);
    /** 更新场景状态。 */
    void updateScenarioStatus(AdminAiUpdateStatusReqVO req);
    /** 获取场景详情。 */
    AdminAiScenarioRespVO getScenario(Long id);
    /** 分页查询场景。 */
    PageResult<AdminAiScenarioRespVO> pageScenarios(AdminAiScenarioPageReqVO req);
}
