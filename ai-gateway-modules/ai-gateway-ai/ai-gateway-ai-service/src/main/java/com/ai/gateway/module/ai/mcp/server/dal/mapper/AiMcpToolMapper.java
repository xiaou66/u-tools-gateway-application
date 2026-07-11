package com.ai.gateway.module.ai.mcp.server.dal.mapper;

import com.ai.gateway.module.ai.mcp.server.dal.dataobject.AiMcpToolDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Optional;

/**
 * 外部 MCP Tool Mapper，维护 tools/list 同步后的工具快照。
 */
@Mapper
public interface AiMcpToolMapper extends BaseMapper<AiMcpToolDO> {
    /**
     * 按 Server 查询工具快照，用于同步差异和 Server 级授权展开。
     *
     * @param serverId 外部 MCP Server ID
     * @return 工具快照列表
     */
    default List<AiMcpToolDO> selectByServerId(Long serverId) {
        return selectList(new LambdaQueryWrapper<AiMcpToolDO>()
                .eq(AiMcpToolDO::getServerId, serverId)
                .orderByAsc(AiMcpToolDO::getName)
                .orderByAsc(AiMcpToolDO::getId));
    }

    /**
     * 按 Gateway 暴露工具名查询快照，用于 tools/call 路由。
     *
     * @param exposedName Gateway 暴露名
     * @return 工具快照
     */
    default Optional<AiMcpToolDO> selectByExposedName(String exposedName) {
        return Optional.ofNullable(selectOne(new LambdaQueryWrapper<AiMcpToolDO>()
                .eq(AiMcpToolDO::getExposedName, exposedName)));
    }

    /**
     * 按 Server 物理删除全部 Tool 快照，调用前必须先清理 Capability 关系。
     *
     * @param serverId Server 主键
     * @return 删除行数
     */
    default int deleteByServerId(Long serverId) {
        return delete(new LambdaQueryWrapper<AiMcpToolDO>()
                .eq(AiMcpToolDO::getServerId, serverId));
    }
}
