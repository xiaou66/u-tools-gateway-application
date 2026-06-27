package com.ai.gateway.module.system.tag.service;

import com.ai.gateway.module.system.api.tag.dto.TagBatchListReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagListReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagReplaceReqDTO;
import com.ai.gateway.module.system.api.tag.dto.TagRespDTO;
import com.ai.gateway.module.system.tag.controller.admin.vo.AdminSystemTagRespVO;
import com.ai.gateway.module.system.tag.convert.SystemTagConvert;
import com.ai.gateway.module.system.tag.dal.dataobject.SystemTagDO;
import com.ai.gateway.module.system.tag.dal.dataobject.SystemTagMappingDO;
import com.ai.gateway.module.system.tag.dal.mapper.SystemTagMapper;
import com.ai.gateway.module.system.tag.dal.mapper.SystemTagMappingMapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 系统标签服务实现，负责标签字典去重和资源标签整体替换。
 */
@Service
@RequiredArgsConstructor
public class SystemTagServiceImpl extends ServiceImpl<SystemTagMapper, SystemTagDO> implements SystemTagService {
    /**
     * UUID 分隔符，用于生成无横线更新批次 key。
     */
    private static final String UUID_SEPARATOR = "-";

    /**
     * 空字符串替换值，用于压缩 UUID。
     */
    private static final String EMPTY_TEXT = "";

    private final SystemTagMapper tagMapper;
    private final SystemTagMappingMapper tagMappingMapper;

    /**
     * 按资源和用途整体替换标签，避免旧标签残留。
     *
     * @param req 标签替换请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceTags(TagReplaceReqDTO req) {
        List<String> tagNames = normalizeTagNames(req.getTagNames());
        if (tagNames.isEmpty()) {
            tagMappingMapper.deleteByRef(req.getModule(), req.getPurpose(), req.getRefId());
            return;
        }
        String updateKey = newUpdateKey();
        upsertMappings(req, tagNames, updateKey);
        tagMappingMapper.deleteByRefAndUpdateKeyNot(
                req.getModule(), req.getPurpose(), req.getRefId(), updateKey);
    }

    /**
     * 查询单个资源标签。
     *
     * @param req 标签查询请求
     * @return 标签列表
     */
    @Override
    public List<TagRespDTO> listTags(TagListReqDTO req) {
        List<SystemTagMappingDO> mappings = tagMappingMapper.selectByRef(
                req.getModule(), req.getPurpose(), req.getRefId());
        return listTagsByMappings(mappings);
    }

    /**
     * 批量查询资源标签，并按 refId 分组。
     *
     * @param req 批量查询请求
     * @return 资源 ID 到标签列表的映射
     */
    @Override
    public Map<Long, List<TagRespDTO>> listTagsByRefIds(TagBatchListReqDTO req) {
        if (CollectionUtils.isEmpty(req.getRefIds())) {
            return Map.of();
        }
        List<SystemTagMappingDO> mappings = tagMappingMapper.selectByRefs(
                req.getModule(), req.getPurpose(), req.getRefIds());
        return groupTagsByRefId(mappings);
    }

    /**
     * 按用途查询标签列表。
     *
     * @param purpose 标签用途
     * @return 后台标签响应列表
     */
    @Override
    public List<AdminSystemTagRespVO> listByPurpose(String purpose) {
        return SystemTagConvert.INSTANCE.toAdminRespVOList(tagMapper.selectByPurpose(purpose));
    }

    private void upsertMappings(TagReplaceReqDTO req, List<String> tagNames, String updateKey) {
        List<SystemTagMappingDO> mappings = tagNames.stream()
                .map(tagName -> getOrCreateTag(tagName, req.getPurpose()))
                .map(tagDO -> newMapping(req, tagDO.getId(), updateKey))
                .toList();
        tagMappingMapper.upsertBatch(mappings);
    }

    private SystemTagDO getOrCreateTag(String name, String purpose) {
        return tagMapper.selectByNameAndPurpose(name, purpose).orElseGet(() -> {
            SystemTagDO tagDO = new SystemTagDO();
            tagDO.setName(name);
            tagDO.setPurpose(purpose);
            tagMapper.insert(tagDO);
            return tagDO;
        });
    }

    private SystemTagMappingDO newMapping(TagReplaceReqDTO req, Long tagId, String updateKey) {
        SystemTagMappingDO mappingDO = new SystemTagMappingDO();
        mappingDO.setModule(req.getModule());
        mappingDO.setPurpose(req.getPurpose());
        mappingDO.setRefId(req.getRefId());
        mappingDO.setTagId(tagId);
        mappingDO.setUpdateKey(updateKey);
        return mappingDO;
    }

    private Map<Long, List<TagRespDTO>> groupTagsByRefId(List<SystemTagMappingDO> mappings) {
        if (CollectionUtils.isEmpty(mappings)) {
            return Map.of();
        }
        Map<Long, SystemTagDO> tagsById = listTagsById(mappings);
        Map<Long, List<SystemTagMappingDO>> mappingsByRefId = mappings.stream()
                .collect(Collectors.groupingBy(SystemTagMappingDO::getRefId));
        return mappingsByRefId.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> toTagRespDTOList(entry.getValue(), tagsById)));
    }

    private List<TagRespDTO> listTagsByMappings(List<SystemTagMappingDO> mappings) {
        if (CollectionUtils.isEmpty(mappings)) {
            return List.of();
        }
        Map<Long, SystemTagDO> tagsById = listTagsById(mappings);
        return toTagRespDTOList(mappings, tagsById);
    }

    private Map<Long, SystemTagDO> listTagsById(List<SystemTagMappingDO> mappings) {
        List<Long> tagIds = mappings.stream().map(SystemTagMappingDO::getTagId).distinct().toList();
        return tagMapper.selectTagsByIds(tagIds).stream()
                .collect(Collectors.toMap(SystemTagDO::getId, Function.identity()));
    }

    private List<TagRespDTO> toTagRespDTOList(
            List<SystemTagMappingDO> mappings, Map<Long, SystemTagDO> tagsById) {
        List<SystemTagDO> orderedTags = filterOrderedTags(mappings, tagsById);
        return SystemTagConvert.INSTANCE.toRespDTOList(orderedTags);
    }

    private List<SystemTagDO> filterOrderedTags(
            List<SystemTagMappingDO> mappings, Map<Long, SystemTagDO> tagsById) {
        List<SystemTagDO> orderedTags = new ArrayList<>();
        for (SystemTagMappingDO mapping : mappings) {
            SystemTagDO tagDO = tagsById.get(mapping.getTagId());
            if (tagDO != null && mapping.getPurpose().equals(tagDO.getPurpose())) {
                orderedTags.add(tagDO);
            }
        }
        return orderedTags;
    }

    private List<String> normalizeTagNames(List<String> tagNames) {
        if (CollectionUtils.isEmpty(tagNames)) {
            return List.of();
        }
        return tagNames.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .collect(Collectors.toCollection(LinkedHashSet::new))
                .stream()
                .toList();
    }

    private String newUpdateKey() {
        return UUID.randomUUID().toString().replace(UUID_SEPARATOR, EMPTY_TEXT);
    }
}
