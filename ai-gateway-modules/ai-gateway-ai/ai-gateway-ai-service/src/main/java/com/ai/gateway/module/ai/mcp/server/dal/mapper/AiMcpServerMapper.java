package com.ai.gateway.module.ai.mcp.server.dal.mapper;

import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpServerDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.Optional;

/**
 * 外部 MCP Server Mapper，提供按稳定 key 查询配置的能力。
 */
@Mapper
public interface AiMcpServerMapper extends BaseMapper<AiMcpServerDO> {
    /**
     * 按 Server key 查询配置，key 同时也是聚合工具命名空间。
     *
     * @param key Server 稳定标识
     * @return Server 配置
     */
    default Optional<AiMcpServerDO> selectByKey(String key) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<AiMcpServerDO>()
                .eq(AiMcpServerDO::getKey, key)));
    }
}
