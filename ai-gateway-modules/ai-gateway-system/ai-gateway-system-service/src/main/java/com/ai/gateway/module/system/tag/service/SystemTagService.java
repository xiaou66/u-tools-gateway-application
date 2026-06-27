package com.ai.gateway.module.system.tag.service;

import com.ai.gateway.module.system.api.tag.TagApi;
import com.ai.gateway.module.system.tag.controller.admin.vo.AdminSystemTagRespVO;
import com.ai.gateway.module.system.tag.dal.dataobject.SystemTagDO;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * 系统标签服务，继承跨模块 API 并补充 system 模块内部管理查询能力。
 */
public interface SystemTagService extends TagApi, IService<SystemTagDO> {
    /**
     * 按用途查询标签列表，用于后台标签选择器。
     *
     * @param purpose 标签用途
     * @return 标签列表
     */
    List<AdminSystemTagRespVO> listByPurpose(String purpose);
}
