package com.ai.gateway.module.ai.capability.dal.mapper;

import com.ai.gateway.module.ai.capability.dal.dataobject.AiCapabilityDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.util.StringUtils;

import java.util.Optional;

/**
 * AI 能力 Mapper，封装能力 key、类型和风险等级查询。
 */
@Mapper
public interface AiCapabilityMapper extends BaseMapper<AiCapabilityDO> {
    /** 按 key 查询能力。 */
    default Optional<AiCapabilityDO> selectByKey(String key) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<AiCapabilityDO>().eq(AiCapabilityDO::getKey, key)));
    }

    /** 分页查询能力。 */
    default Page<AiCapabilityDO> selectPage(
            Page<AiCapabilityDO> page, String keyword, String type, String riskLevel, Integer status) {
        return selectPage(page, new LambdaQueryWrapper<AiCapabilityDO>()
                .eq(StringUtils.hasText(type), AiCapabilityDO::getType, type)
                .eq(StringUtils.hasText(riskLevel), AiCapabilityDO::getRiskLevel, riskLevel)
                .eq(status != null, AiCapabilityDO::getStatus, status)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(AiCapabilityDO::getKey, keyword)
                        .or()
                        .like(AiCapabilityDO::getName, keyword))
                .orderByDesc(AiCapabilityDO::getId));
    }
}
