package com.ai.gateway.module.ai.mcp.token.dal.mapper;

import com.ai.gateway.module.ai.mcp.token.dal.dataobject.AiMcpAccessTokenDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Optional;

/**
 * MCP Access Token Mapper，提供用户令牌查询和运行时哈希鉴权能力。
 */
@Mapper
public interface AiMcpAccessTokenMapper extends BaseMapper<AiMcpAccessTokenDO> {
    /**
     * 按不可逆哈希查询 Token，运行时不接触明文 Token。
     *
     * @param tokenHash Token 哈希
     * @return Token 元数据
     */
    default Optional<AiMcpAccessTokenDO> selectByTokenHash(String tokenHash) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<AiMcpAccessTokenDO>()
                .eq(AiMcpAccessTokenDO::getTokenHash, tokenHash)));
    }

    /**
     * 查询用户自己的 Token 列表，后台不展示明文。
     *
     * @param userId 用户 ID
     * @return Token 元数据列表
     */
    default List<AiMcpAccessTokenDO> selectByUserId(Long userId) {
        return selectList(new LambdaQueryWrapper<AiMcpAccessTokenDO>()
                .eq(AiMcpAccessTokenDO::getUserId, userId)
                .orderByDesc(AiMcpAccessTokenDO::getId));
    }
}
