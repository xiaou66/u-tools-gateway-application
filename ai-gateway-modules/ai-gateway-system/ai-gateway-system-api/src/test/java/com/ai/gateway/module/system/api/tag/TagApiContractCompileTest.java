package com.ai.gateway.module.system.api.tag;

import com.ai.gateway.module.system.api.tag.dto.TagBatchListReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagListReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagReplaceReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagRespDTO;

import java.util.List;
import java.util.Map;

/**
 * 标签 API 合约编译测试，确保跨模块调用方能稳定引用标签接口和 DTO。
 */
class TagApiContractCompileTest {
    /**
     * 编译期校验标签 API 的三类基础操作签名。
     */
    void compileContract(TagApi tagApi) {
        tagApi.replaceTags(new TagReplaceReqDTO());
        List<TagRespDTO> tags = tagApi.listTags(new TagListReqDTO());
        Map<Long, List<TagRespDTO>> tagsByRefId = tagApi.listTagsByRefIds(new TagBatchListReqDTO());
        tags.size();
        tagsByRefId.size();
    }
}
