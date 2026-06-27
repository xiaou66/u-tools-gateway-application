package com.ai.gateway.module.ai.skill.dal.mapper;

import com.ai.gateway.module.ai.skill.dal.dataobject.AiSkillDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.util.StringUtils;

import java.util.Optional;

/**
 * AI Skill Mapper，封装 Skill key 和类型筛选查询。
 */
@Mapper
public interface AiSkillMapper extends BaseMapper<AiSkillDO> {
    /** 按 key 查询 Skill。 */
    default Optional<AiSkillDO> selectByKey(String key) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<AiSkillDO>().eq(AiSkillDO::getKey, key)));
    }

    /** 分页查询 Skill。 */
    default Page<AiSkillDO> selectPage(Page<AiSkillDO> page, String keyword, String type, Integer status) {
        return selectPage(page, new LambdaQueryWrapper<AiSkillDO>()
                .eq(StringUtils.hasText(type), AiSkillDO::getType, type)
                .eq(status != null, AiSkillDO::getStatus, status)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(AiSkillDO::getKey, keyword)
                        .or()
                        .like(AiSkillDO::getName, keyword))
                .orderByDesc(AiSkillDO::getId));
    }
}
