package com.ai.gateway.module.system.api.tag;

import com.ai.gateway.module.system.api.tag.dto.TagBatchListReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagListReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagReplaceReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagRespDTO;

import java.util.List;
import java.util.Map;

/**
 * 标签跨模块 API，供业务模块在保存资源后维护标签集合。
 *
 * <p>标签实现归 system 模块所有，调用方只依赖该 API，避免跨模块直接访问标签表。</p>
 */
public interface TagApi {
    /**
     * 按模块、用途和资源 ID 整体替换标签集合。
     *
     * @param req 标签替换请求
     */
    void replaceTags(TagReplaceReqDTO req);

    /**
     * 查询单个资源在某个用途下的标签。
     *
     * @param req 标签查询请求
     * @return 标签列表
     */
    List<TagRespDTO> listTags(TagListReqDTO req);

    /**
     * 批量查询多个资源在某个用途下的标签。
     *
     * @param req 批量查询请求
     * @return 资源 ID 到标签列表的映射
     */
    Map<Long, List<TagRespDTO>> listTagsByRefIds(TagBatchListReqDTO req);
}
