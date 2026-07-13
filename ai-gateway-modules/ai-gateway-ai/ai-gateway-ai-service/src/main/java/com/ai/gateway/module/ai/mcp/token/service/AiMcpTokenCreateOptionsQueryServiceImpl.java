/*
 * 业务定位：从项目、项目场景关系和场景配置中构建自有 MCP Token 创建页的安全只读投影。
 */
package com.ai.gateway.module.ai.mcp.token.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppMcpTokenCreateProjectOptionRespVO;
import com.ai.gateway.module.ai.project.dal.dataobject.AiProjectDO;
import com.ai.gateway.module.ai.project.dal.mapper.AiProjectMapper;
import com.ai.gateway.module.ai.relation.dal.dataobject.AiProjectScenarioRelDO;
import com.ai.gateway.module.ai.relation.dal.mapper.AiProjectScenarioRelMapper;
import com.ai.gateway.module.ai.scenario.dal.dataobject.AiScenarioDO;
import com.ai.gateway.module.ai.scenario.dal.mapper.AiScenarioMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * MCP Token 创建选项查询实现，通过显式字段映射阻止后台配置详情进入用户响应。
 */
@Service
@RequiredArgsConstructor
public class AiMcpTokenCreateOptionsQueryServiceImpl implements AiMcpTokenCreateOptionsQueryService {
    /** 项目配置 Mapper。 */
    private final AiProjectMapper projectMapper;
    /** 项目场景关系 Mapper。 */
    private final AiProjectScenarioRelMapper projectScenarioRelMapper;
    /** 场景配置 Mapper。 */
    private final AiScenarioMapper scenarioMapper;

    /**
     * 查询启用项目及其已绑定启用场景，数据库排序增加 key 和 id 作为同名数据的确定性边界。
     *
     * @return 安全的项目与场景选项
     */
    @Override
    public List<AppMcpTokenCreateProjectOptionRespVO> listOptions() {
        List<AiProjectDO> projects = selectEnabledProjects();
        if (projects.isEmpty()) {
            return List.of();
        }
        List<AiProjectScenarioRelDO> relations = selectRelations(projects);
        Map<Long, AiScenarioDO> scenariosById = selectEnabledScenarios(relations);
        Map<Long, List<AiScenarioDO>> scenariosByProject = relations.stream()
                .filter(relation -> scenariosById.containsKey(relation.getScenarioId()))
                .collect(Collectors.groupingBy(AiProjectScenarioRelDO::getProjectId,
                        Collectors.mapping(relation -> scenariosById.get(relation.getScenarioId()),
                                Collectors.toList())));
        return projects.stream()
                .map(project -> toProjectOption(project,
                        scenariosByProject.getOrDefault(project.getId(), Collections.emptyList())))
                .toList();
    }

    /** 查询启用项目并建立同名项目的稳定顺序。 */
    private List<AiProjectDO> selectEnabledProjects() {
        return projectMapper.selectList(new LambdaQueryWrapper<AiProjectDO>()
                .eq(AiProjectDO::getStatus, CommonStatusEnum.ENABLE.getStatus())
                .orderByAsc(AiProjectDO::getName)
                .orderByAsc(AiProjectDO::getKey)
                .orderByAsc(AiProjectDO::getId));
    }

    /** 一次查询所有启用项目的绑定关系，避免逐项目读取。 */
    private List<AiProjectScenarioRelDO> selectRelations(List<AiProjectDO> projects) {
        List<Long> projectIds = projects.stream().map(AiProjectDO::getId).toList();
        return projectScenarioRelMapper.selectList(new LambdaQueryWrapper<AiProjectScenarioRelDO>()
                .in(AiProjectScenarioRelDO::getProjectId, projectIds));
    }

    /** 查询绑定范围内的启用场景，并过滤禁用或未绑定配置。 */
    private Map<Long, AiScenarioDO> selectEnabledScenarios(List<AiProjectScenarioRelDO> relations) {
        List<Long> scenarioIds = relations.stream()
                .map(AiProjectScenarioRelDO::getScenarioId)
                .distinct()
                .toList();
        if (scenarioIds.isEmpty()) {
            return Map.of();
        }
        return scenarioMapper.selectList(new LambdaQueryWrapper<AiScenarioDO>()
                        .in(AiScenarioDO::getId, scenarioIds)
                        .eq(AiScenarioDO::getStatus, CommonStatusEnum.ENABLE.getStatus())
                        .orderByAsc(AiScenarioDO::getName)
                        .orderByAsc(AiScenarioDO::getKey)
                        .orderByAsc(AiScenarioDO::getId)).stream()
                .collect(Collectors.toMap(AiScenarioDO::getId, Function.identity()));
    }

    /** 映射项目安全投影，并在每个项目内部恢复场景名称顺序。 */
    private AppMcpTokenCreateProjectOptionRespVO toProjectOption(
            AiProjectDO project, Collection<AiScenarioDO> scenarios) {
        AppMcpTokenCreateProjectOptionRespVO option = new AppMcpTokenCreateProjectOptionRespVO();
        option.setId(project.getId());
        option.setKey(project.getKey());
        option.setName(project.getName());
        option.setDisplayName(project.getDisplayName());
        option.setScenarios(scenarios.stream()
                .sorted(java.util.Comparator.comparing(AiScenarioDO::getName)
                        .thenComparing(AiScenarioDO::getKey)
                        .thenComparing(AiScenarioDO::getId))
                .map(this::toScenarioOption)
                .toList());
        return option;
    }

    /** 映射场景安全投影，禁止描述、工作流和优先级进入响应。 */
    private AppMcpTokenCreateProjectOptionRespVO.ScenarioOption toScenarioOption(AiScenarioDO scenario) {
        AppMcpTokenCreateProjectOptionRespVO.ScenarioOption option =
                new AppMcpTokenCreateProjectOptionRespVO.ScenarioOption();
        option.setId(scenario.getId());
        option.setKey(scenario.getKey());
        option.setName(scenario.getName());
        return option;
    }
}
