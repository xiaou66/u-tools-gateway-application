package com.ai.gateway.module.system.tag.service;

import com.ai.gateway.module.system.api.tag.dto.TagBatchListReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagReplaceReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagRespDTO;
import com.ai.gateway.module.system.tag.dal.dataobject.SystemTagDO;
import com.ai.gateway.module.system.tag.dal.dataobject.SystemTagMappingDO;
import com.ai.gateway.module.system.tag.dal.mapper.SystemTagMapper;
import com.ai.gateway.module.system.tag.dal.mapper.SystemTagMappingMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

/**
 * 系统标签服务测试，验证替换、去重、清空和批量查询语义。
 */
@ExtendWith(MockitoExtension.class)
class SystemTagServiceImplTest {
    /**
     * 标签字典 Mapper。
     */
    @Mock
    private SystemTagMapper tagMapper;

    /**
     * 标签映射 Mapper。
     */
    @Mock
    private SystemTagMappingMapper tagMappingMapper;

    /**
     * 被测标签服务。
     */
    @InjectMocks
    private SystemTagServiceImpl tagService;

    /**
     * 替换标签时应先 upsert 本轮映射，再按 updateKey 清理未命中的旧映射。
     */
    @Test
    @SuppressWarnings("unchecked")
    void replaceTags_shouldNormalizeAndReplaceTags() {
        TagReplaceReqDTO req = new TagReplaceReqDTO();
        req.setModule("PROJECT");
        req.setPurpose("TECH_STACK");
        req.setRefId(1L);
        req.setTagNames(List.of(" Java ", "", "Spring Boot", "Java"));
        when(tagMapper.selectByNameAndPurpose("Java", "TECH_STACK")).thenReturn(Optional.of(tag(10L, "Java")));
        when(tagMapper.selectByNameAndPurpose("Spring Boot", "TECH_STACK")).thenReturn(Optional.of(tag(11L, "Spring Boot")));

        tagService.replaceTags(req);

        verify(tagMappingMapper, never()).deleteByRef("PROJECT", "TECH_STACK", 1L);
        ArgumentCaptor<List<SystemTagMappingDO>> captor = ArgumentCaptor.forClass(List.class);
        verify(tagMappingMapper).upsertBatch(captor.capture());
        List<SystemTagMappingDO> mappings = captor.getValue();
        assertEquals(List.of(10L, 11L), mappings.stream().map(SystemTagMappingDO::getTagId).toList());
        verify(tagMappingMapper).deleteByRefAndUpdateKeyNot(
                "PROJECT", "TECH_STACK", 1L, mappings.get(0).getUpdateKey());
    }

    /**
     * 空标签集合表示清空该用途标签，不应创建新的映射。
     */
    @Test
    void replaceTags_shouldOnlyDeleteWhenTagNamesEmpty() {
        TagReplaceReqDTO req = new TagReplaceReqDTO();
        req.setModule("PROJECT");
        req.setPurpose("GENERAL");
        req.setRefId(1L);

        tagService.replaceTags(req);

        verify(tagMappingMapper).deleteByRef("PROJECT", "GENERAL", 1L);
        verifyNoMoreInteractions(tagMappingMapper);
    }

    /**
     * 批量查询应按资源 ID 分组，并忽略用途不一致的脏映射。
     */
    @Test
    void listTagsByRefIds_shouldGroupByRefIdAndFilterPurposeMismatch() {
        TagBatchListReqDTO req = new TagBatchListReqDTO();
        req.setModule("PROJECT");
        req.setPurpose("TECH_STACK");
        req.setRefIds(List.of(1L, 2L));
        when(tagMappingMapper.selectByRefs("PROJECT", "TECH_STACK", List.of(1L, 2L)))
                .thenReturn(List.of(mapping(1L, 10L), mapping(2L, 11L), mapping(2L, 12L)));
        when(tagMapper.selectTagsByIds(List.of(10L, 11L, 12L)))
                .thenReturn(List.of(tag(10L, "Java"), tag(11L, "Spring Boot"), tag(12L, "legacy", "GENERAL")));

        Map<Long, List<TagRespDTO>> result = tagService.listTagsByRefIds(req);

        assertEquals(List.of("Java"), result.get(1L).stream().map(TagRespDTO::getName).toList());
        assertEquals(List.of("Spring Boot"), result.get(2L).stream().map(TagRespDTO::getName).toList());
    }

    private SystemTagDO tag(Long id, String name) {
        return tag(id, name, "TECH_STACK");
    }

    private SystemTagDO tag(Long id, String name, String purpose) {
        SystemTagDO tag = new SystemTagDO();
        tag.setId(id);
        tag.setName(name);
        tag.setPurpose(purpose);
        return tag;
    }

    private SystemTagMappingDO mapping(Long refId, Long tagId) {
        SystemTagMappingDO mapping = new SystemTagMappingDO();
        mapping.setModule("PROJECT");
        mapping.setPurpose("TECH_STACK");
        mapping.setRefId(refId);
        mapping.setTagId(tagId);
        return mapping;
    }
}
