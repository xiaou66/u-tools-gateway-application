/*
 * 业务定位：身份与授权操作的安全审计主流程。适用于写入、筛选、详情和受控清空；
 * 结构化白名单与清空后新证据必须集中维护，避免审计表自身成为敏感信息来源。
 */
package com.ai.gateway.module.system.audit.service;

import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditClearReqVO;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditEventOptionRespVO;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditPageReqVO;
import com.ai.gateway.module.system.audit.controller.admin.vo.SystemAuditRespVO;
import com.ai.gateway.module.system.audit.dal.dataobject.SystemOperationAuditDO;
import com.ai.gateway.module.system.auth.support.SystemPasswordService;
import com.ai.gateway.module.system.permission.service.SystemAuthorizationQueryService;
import com.ai.gateway.module.system.user.dal.dataobject.SystemUserDO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * 系统审计实现，通过结构化字段白名单阻断密码、Token 和凭据进入审计表。
 */
@Service
@RequiredArgsConstructor
public class SystemAuditServiceImpl implements SystemAuditService {
    /** 超级管理员角色编码。 */
    private static final String SUPER_ADMIN = "super_admin";
    /** 摘要字段白名单，顺序同时稳定 JSON 展示。 */
    private static final List<String> SAFE_SUMMARY_KEYS = List.of(
            "displayName", "enabled", "roles", "permissions", "before", "after",
            "affectedTokenCount", "failedCategory", "clearedCount");
    /** 变更前后状态允许出现的业务字段。 */
    private static final List<String> SAFE_STATE_KEYS = List.of(
            "displayName", "description", "enabled", "roles", "permissions");
    /** Jackson 结构化序列化器，配置固定后可安全并发复用。 */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    /** 审计事务仓库。 */
    private final SystemAuditRepository repository;
    /** 密码服务。 */
    private final SystemPasswordService passwordService;
    /** 实时角色查询。 */
    private final SystemAuthorizationQueryService authorizationQueryService;

    /** 写入审计；摘要序列化或数据库失败都向调用方抛出。 */
    @Override
    public void record(SystemAuditCommand command) {
        SystemAuditEventCatalog.labelOf(command.getEventType());
        enrichOperatorSnapshot(command);
        repository.insert(toDataObject(command));
    }

    /** 独立事务保证失败事件或提交后副作用证据不受调用方事务状态影响。 */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void recordIndependent(SystemAuditCommand command) {
        record(command);
    }

    /** 按组合条件倒序分页。 */
    @Override
    public PageResult<SystemAuditRespVO> page(SystemAuditPageReqVO req) {
        Page<SystemOperationAuditDO> page = repository.page(req);
        return new PageResult<>(page.getRecords().stream().map(this::toResponse).toList(), page.getTotal());
    }

    /** 查询单条系统审计详情。 */
    @Override
    public SystemAuditRespVO get(Long id) {
        SystemOperationAuditDO audit = repository.findById(id);
        if (audit == null) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "系统审计记录不存在");
        }
        return toResponse(audit);
    }

    /** 按固定业务顺序返回后端唯一事件目录。 */
    @Override
    public List<SystemAuditEventOptionRespVO> listEventOptions() {
        return SystemAuditEventCatalog.options().stream().map(definition -> {
            SystemAuditEventOptionRespVO response = new SystemAuditEventOptionRespVO();
            response.setValue(definition.value());
            response.setLabel(definition.label());
            return response;
        }).toList();
    }

    /**
     * 清空事务只操作系统审计表，并在删除后立即写入唯一的新清空事件。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clear(Long operatorId, String sourceIp, SystemAuditClearReqVO req) {
        SystemUserDO operator = repository.findUser(operatorId);
        if (operator == null || !authorizationQueryService.getEnabledRoleCodes(operatorId).contains(SUPER_ADMIN)) {
            throw exception(GlobalErrorCodeConstants.FORBIDDEN, "只有超级管理员可以清空系统审计");
        }
        if (!passwordService.matches(req.getCurrentPassword(), operator.getPasswordHash())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "当前密码错误");
        }
        int clearedCount = repository.deleteAll();
        record(clearCommand(operator, sourceIp, clearedCount));
    }

    /** 创建清空完成后的唯一新审计证据。 */
    private SystemAuditCommand clearCommand(SystemUserDO operator, String sourceIp, int clearedCount) {
        SystemAuditCommand command = new SystemAuditCommand();
        command.setEventType(SystemAuditEventTypes.AUDIT_CLEARED);
        command.setOperatorUserId(operator.getId());
        command.setOperatorDisplaySnapshot(operator.getDisplayName());
        command.setTargetType(SystemAuditValues.TARGET_SYSTEM_AUDIT);
        command.setSourceIp(sourceIp);
        command.setResultStatus(SystemAuditValues.RESULT_SUCCESS);
        command.setSummary(Map.of("clearedCount", clearedCount));
        return command;
    }

    /** 在调用方未提供快照时补充操作者当时的展示名称。 */
    private void enrichOperatorSnapshot(SystemAuditCommand command) {
        if (command.getOperatorUserId() == null || command.getOperatorDisplaySnapshot() != null) {
            return;
        }
        SystemUserDO operator = repository.findUser(command.getOperatorUserId());
        if (operator != null) {
            command.setOperatorDisplaySnapshot(operator.getDisplayName());
        }
    }

    /** 将审计命令转换为持久化实体并固定业务发生时间。 */
    private SystemOperationAuditDO toDataObject(SystemAuditCommand command) {
        SystemOperationAuditDO audit = new SystemOperationAuditDO();
        audit.setEventType(command.getEventType());
        audit.setOperatorUserId(command.getOperatorUserId());
        audit.setOperatorDisplaySnapshot(command.getOperatorDisplaySnapshot());
        audit.setTargetType(command.getTargetType());
        audit.setTargetId(command.getTargetId());
        audit.setTargetDisplaySnapshot(command.getTargetDisplaySnapshot());
        audit.setSourceIp(command.getSourceIp());
        audit.setResultStatus(command.getResultStatus());
        audit.setChangeSummary(serializeSafeSummary(command.getSummary()));
        audit.setErrorSummary(command.getErrorSummary());
        audit.setOccurredAt(LocalDateTime.now());
        return audit;
    }

    /** 仅序列化安全白名单字段，序列化失败必须中止业务事务。 */
    private String serializeSafeSummary(Map<String, Object> summary) {
        if (summary == null || summary.isEmpty()) {
            return null;
        }
        Map<String, Object> safeSummary = new LinkedHashMap<>();
        SAFE_SUMMARY_KEYS.stream()
                .filter(summary::containsKey)
                .forEach(key -> safeSummary.put(key, sanitizeSummaryValue(key, summary.get(key))));
        try {
            return OBJECT_MAPPER.writeValueAsString(safeSummary);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("系统审计摘要序列化失败", ex);
        }
    }

    /** 对 before/after 嵌套状态再次执行字段白名单，阻断敏感键嵌套绕过。 */
    private Object sanitizeSummaryValue(String key, Object value) {
        if (!("before".equals(key) || "after".equals(key)) || !(value instanceof Map<?, ?> state)) {
            return value;
        }
        Map<String, Object> safeState = new LinkedHashMap<>();
        SAFE_STATE_KEYS.stream()
                .filter(state::containsKey)
                .forEach(stateKey -> safeState.put(stateKey, state.get(stateKey)));
        return safeState;
    }

    /** 转换完整但不含凭据的系统审计响应。 */
    private SystemAuditRespVO toResponse(SystemOperationAuditDO audit) {
        SystemAuditRespVO response = new SystemAuditRespVO();
        response.setId(audit.getId());
        response.setEventType(audit.getEventType());
        response.setEventName(SystemAuditEventCatalog.labelOf(audit.getEventType()));
        response.setOperatorUserId(audit.getOperatorUserId());
        response.setOperatorDisplaySnapshot(audit.getOperatorDisplaySnapshot());
        response.setTargetType(audit.getTargetType());
        response.setTargetId(audit.getTargetId());
        response.setTargetDisplaySnapshot(audit.getTargetDisplaySnapshot());
        response.setSourceIp(audit.getSourceIp());
        response.setResultStatus(audit.getResultStatus());
        response.setChangeSummary(audit.getChangeSummary());
        response.setErrorSummary(audit.getErrorSummary());
        response.setOccurredAt(audit.getOccurredAt());
        return response;
    }
}
