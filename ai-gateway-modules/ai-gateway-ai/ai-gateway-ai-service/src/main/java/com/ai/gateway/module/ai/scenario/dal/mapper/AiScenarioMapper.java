package com.ai.gateway.module.ai.scenario.dal.mapper;

import com.ai.gateway.module.ai.scenario.dal.dataobject.AiScenarioDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.util.StringUtils;

import java.util.Optional;

/**
 * AI 场景 Mapper，封装场景 key 查询和后台分页查询。
 */
@Mapper
public interface AiScenarioMapper extends BaseMapper<AiScenarioDO> {
    /** 按 key 查询场景。 */
    default Optional<AiScenarioDO> selectByKey(String key) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<AiScenarioDO>().eq(AiScenarioDO::getKey, key)));
    }

    /** 分页查询场景。 */
    default Page<AiScenarioDO> selectPage(Page<AiScenarioDO> page, String keyword, Integer status) {
        return selectPage(page, new LambdaQueryWrapper<AiScenarioDO>()
                .eq(status != null, AiScenarioDO::getStatus, status)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(AiScenarioDO::getKey, keyword)
                        .or()
                        .like(AiScenarioDO::getName, keyword))
                .orderByAsc(AiScenarioDO::getPriority)
                .orderByDesc(AiScenarioDO::getId));
    }
}
