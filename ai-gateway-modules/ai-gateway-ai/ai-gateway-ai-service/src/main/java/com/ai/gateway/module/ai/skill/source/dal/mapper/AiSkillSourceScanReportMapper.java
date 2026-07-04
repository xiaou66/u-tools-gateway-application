package com.ai.gateway.module.ai.skill.source.dal.mapper;

import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillSourceScanReportDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * Skill Source 扫描报告 Mapper，供导入和更新检查保存诊断结果。
 */
@Mapper
public interface AiSkillSourceScanReportMapper extends BaseMapper<AiSkillSourceScanReportDO> {
}
