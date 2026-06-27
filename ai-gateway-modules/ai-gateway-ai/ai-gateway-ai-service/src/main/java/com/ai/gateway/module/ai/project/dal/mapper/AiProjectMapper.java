package com.ai.gateway.module.ai.project.dal.mapper;

import com.ai.gateway.module.ai.project.dal.dataobject.AiProjectDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.util.StringUtils;

import java.util.Optional;

/**
 * AI 项目 Mapper，封装按 key 和分页查询的常用访问。
 */
@Mapper
public interface AiProjectMapper extends BaseMapper<AiProjectDO> {
    /**
     * 按 key 查询项目。
     *
     * @param key 项目唯一标识
     * @return 项目实体
     */
    default Optional<AiProjectDO> selectByKey(String key) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<AiProjectDO>().eq(AiProjectDO::getKey, key)));
    }

    /**
     * 分页查询项目。
     *
     * @param page 分页参数
     * @param keyword 关键字
     * @param status 状态
     * @return 分页结果
     */
    default Page<AiProjectDO> selectPage(Page<AiProjectDO> page, String keyword, Integer status) {
        return selectPage(page, new LambdaQueryWrapper<AiProjectDO>()
                .eq(status != null, AiProjectDO::getStatus, status)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(AiProjectDO::getKey, keyword)
                        .or()
                        .like(AiProjectDO::getName, keyword)
                        .or()
                        .like(AiProjectDO::getDisplayName, keyword))
                .orderByDesc(AiProjectDO::getId));
    }
}
